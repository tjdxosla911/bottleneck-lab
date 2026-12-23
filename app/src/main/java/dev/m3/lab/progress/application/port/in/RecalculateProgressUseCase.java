package dev.m3.lab.progress.application.port.in;

import dev.m3.lab.global.variant.VariantSpecific;
import dev.m3.lab.progress.domain.ProgressResult;

/** An assignee saves a task's progress; the project's numbers must follow. */
public interface RecalculateProgressUseCase extends VariantSpecific {

    Outcome save(long taskId, int progress);

    /** @param nodesRead WBS rows loaded  @param rowsWritten snapshot rows upserted */
    record Outcome(int nodesRead, int rowsWritten, ProgressResult root) {
    }
}
