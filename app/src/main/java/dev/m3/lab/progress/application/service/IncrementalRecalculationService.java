package dev.m3.lab.progress.application.service;

import dev.m3.lab.global.variant.Variant;
import dev.m3.lab.progress.application.port.in.RecalculateProgressUseCase;
import dev.m3.lab.progress.application.port.out.LoadWbsPort;
import dev.m3.lab.progress.application.port.out.LoadWbsPort.ChildSnapshot;
import dev.m3.lab.progress.application.port.out.PolicyPort;
import dev.m3.lab.progress.application.port.out.ProjectLockPort;
import dev.m3.lab.progress.application.port.out.SnapshotPort;
import dev.m3.lab.progress.application.port.out.UpdateWbsPort;
import dev.m3.lab.progress.domain.ProgressCalculator;
import dev.m3.lab.progress.domain.ProgressPolicy;
import dev.m3.lab.progress.domain.ProgressResult;
import dev.m3.lab.progress.domain.WbsNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * AFTER: recalculate the saved task, then walk up its ancestors only.
 * Each parent is rebuilt from its children's snapshot rows, so the cost follows the depth of the tree, not its size.
 * If today's rows are not there yet (the nightly rebuild has not run), it falls back to a full rebuild once.
 */
@Service
public class IncrementalRecalculationService implements RecalculateProgressUseCase {

    private final LoadWbsPort wbs;
    private final UpdateWbsPort update;
    private final PolicyPort policies;
    private final SnapshotPort snapshots;
    private final ProjectLockPort lock;
    private final SnapshotRebuilder rebuilder;

    public IncrementalRecalculationService(LoadWbsPort wbs, UpdateWbsPort update, PolicyPort policies,
                                           SnapshotPort snapshots, ProjectLockPort lock, SnapshotRebuilder rebuilder) {
        this.wbs = wbs;
        this.update = update;
        this.policies = policies;
        this.snapshots = snapshots;
        this.lock = lock;
        this.rebuilder = rebuilder;
    }

    @Override
    public Variant variant() {
        return Variant.AFTER;
    }

    @Override
    @Transactional
    public Outcome save(long taskId, int progress) {
        long projectId = wbs.projectIdOf(taskId);
        lock.lock(projectId);
        update.updateProgress(taskId, progress);

        LocalDate today = ProgressClock.today();
        ProgressPolicy policy = policies.activePolicy(projectId);
        WbsNode node = wbs.load(taskId).orElseThrow();
        ProgressResult result = ProgressCalculator.leaf(node, policies.mapping(projectId), policy);
        snapshots.save(node.id(), result, today, policy.version());
        int read = 1;
        int written = 1;

        Long parentId = node.parentId();
        while (parentId != null) {
            List<ChildSnapshot> children = wbs.childrenWithSnapshot(parentId, today);
            read += children.size();
            List<ProgressResult> results = new ArrayList<>(children.size());
            for (ChildSnapshot child : children) {
                if (child.snapshot().isEmpty()) {
                    SnapshotRebuilder.Rebuilt r = rebuilder.rebuildLocked(projectId);
                    return new Outcome(read + r.nodesRead(), written + r.rowsWritten(), Optional.of(r.root()));
                }
                results.add(child.snapshot().get());
            }
            result = ProgressCalculator.rollup(results, policy);
            snapshots.save(parentId, result, today, policy.version());
            written++;
            WbsNode parent = wbs.load(parentId).orElseThrow();
            read++;
            parentId = parent.parentId();
        }
        return new Outcome(read, written, Optional.of(result));
    }
}
