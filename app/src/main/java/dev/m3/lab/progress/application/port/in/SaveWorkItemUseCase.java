package dev.m3.lab.progress.application.port.in;

import java.math.BigDecimal;

/** AFTER: a work item changes, its task and the task's ancestors are re-aggregated in the same transaction. */
public interface SaveWorkItemUseCase {

    /** PATH locks each node on the way up before computing it; NONE exists only to show lost updates. */
    enum Locking { PATH, NONE }

    sealed interface Change {
        record SetProgress(long itemId, BigDecimal progress) implements Change { }
        record Deactivate(long itemId) implements Change { }
        record Add(long taskId, BigDecimal progress) implements Change { }
        record Delete(long itemId) implements Change { }
    }

    Outcome save(Change change, Locking locking);

    record Outcome(long taskId, int itemsRead, int nodesRead, int rowsWritten, BigDecimal rootPercent) { }
}
