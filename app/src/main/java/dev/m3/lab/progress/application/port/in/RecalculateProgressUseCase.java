package dev.m3.lab.progress.application.port.in;

import dev.m3.lab.global.variant.VariantSpecific;
import dev.m3.lab.progress.domain.ProgressResult;

import java.util.Optional;

/**
 * An assignee saves a task's progress. The two sides differ in when the parents and the project total follow:
 * BEFORE records the value only and leaves the totals to the next batch or manual run;
 * AFTER recalculates the saved task's ancestors in the same transaction.
 */
public interface RecalculateProgressUseCase extends VariantSpecific {

    Outcome save(long taskId, int progress);

    /**
     * @param nodesRead   WBS rows loaded for calculation
     * @param rowsWritten snapshot rows upserted
     * @param root        the project total after this call; empty when the save did not recalculate it
     */
    record Outcome(int nodesRead, int rowsWritten, Optional<ProgressResult> root) {

        public static Outcome recordedOnly() {
            return new Outcome(0, 0, Optional.empty());
        }
    }
}
