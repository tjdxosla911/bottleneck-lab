package dev.m3.lab.progress.application.service;

import dev.m3.lab.progress.application.port.in.SaveWorkItemUseCase;
import dev.m3.lab.progress.application.port.out.WorkItemPort;
import dev.m3.lab.progress.application.port.out.WorkloadTreePort;
import dev.m3.lab.progress.domain.WorkItemRollup;
import dev.m3.lab.progress.domain.WorkItemRollup.Child;
import dev.m3.lab.progress.domain.WorkItemRollup.Item;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * AFTER. Re-aggregate the one task the item belongs to (at most ~100 rows), then each ancestor from its children.
 * Adds, deletes and deactivations go through the same path because they change the count, not only the sum.
 * <p>
 * Locking: each node is locked right before it is computed, from the task up. Paths share only their upper part
 * and take it in the same order, so two saves cannot deadlock; a save that waits recomputes after the other
 * commits and so sees its value. The root is held only for the last step.
 */
@Service
public class WorkItemSaveService implements SaveWorkItemUseCase {

    private final WorkItemPort items;
    private final WorkloadTreePort tree;

    public WorkItemSaveService(WorkItemPort items, WorkloadTreePort tree) {
        this.items = items;
        this.tree = tree;
    }

    @Override
    @Transactional
    public Outcome save(Change change, Locking locking) {
        long taskId = switch (change) {
            case Change.SetProgress c -> items.setProgress(c.itemId(), c.progress());
            case Change.Deactivate c -> items.deactivate(c.itemId());
            case Change.Add c -> items.add(c.taskId(), c.progress());
            case Change.Delete c -> items.delete(c.itemId());
        };
        List<Long> path = tree.pathToRoot(taskId);
        int itemsRead = 0, nodesRead = 0;
        BigDecimal value = null;
        for (long nodeId : path) {
            if (locking == Locking.PATH) tree.lock(nodeId);
            if (nodeId == taskId) {
                List<Item> its = items.itemsOf(taskId);
                itemsRead = its.size();
                value = WorkItemRollup.task(its);
            } else {
                List<Child> children = tree.childrenOf(nodeId);
                nodesRead += children.size();
                value = WorkItemRollup.parent(children);
            }
            tree.write(nodeId, value);
        }
        return new Outcome(taskId, itemsRead, nodesRead, path.size(), value);
    }
}
