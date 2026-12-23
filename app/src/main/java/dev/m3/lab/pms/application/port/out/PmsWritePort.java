package dev.m3.lab.pms.application.port.out;

import dev.m3.lab.pms.application.port.out.PmsReadPort.HistoryEntry;
import dev.m3.lab.pms.application.port.out.PmsReadPort.TaskRow;
import dev.m3.lab.pms.domain.WorkItem;

import java.util.List;

public interface PmsWritePort {

    /** Saves only if the item is still in {@code before}'s state; false means someone else moved it first. */
    boolean move(WorkItem before, WorkItem after);

    void record(HistoryEntry entry);

    /** Replaces tasks, items and history in one go (demo reset). */
    void replaceScenario(List<TaskRow> tasks, List<WorkItem> items, List<HistoryEntry> history);
}
