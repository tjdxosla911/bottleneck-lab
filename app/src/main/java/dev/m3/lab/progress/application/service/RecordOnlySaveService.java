package dev.m3.lab.progress.application.service;

import dev.m3.lab.global.variant.Variant;
import dev.m3.lab.progress.application.port.in.RecalculateProgressUseCase;
import dev.m3.lab.progress.application.port.out.UpdateWbsPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * BEFORE: a save records the typed value and nothing else. No snapshot is touched, no lock is taken.
 * Parents and the project total move only when the nightly batch or a manual run
 * ({@link SnapshotRebuilder}) recalculates the whole project; until then they show the previous values.
 * The save itself is cheap; the cost is that the totals are late.
 */
@Service
public class RecordOnlySaveService implements RecalculateProgressUseCase {

    private final UpdateWbsPort update;

    public RecordOnlySaveService(UpdateWbsPort update) {
        this.update = update;
    }

    @Override
    public Variant variant() {
        return Variant.BEFORE;
    }

    @Override
    @Transactional
    public Outcome save(long taskId, int progress) {
        update.updateProgress(taskId, progress);
        return Outcome.recordedOnly();
    }
}
