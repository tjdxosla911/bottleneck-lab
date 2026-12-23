package dev.m3.lab.progress.application.service;

import dev.m3.lab.progress.application.port.in.RecalculateWorkloadUseCase;
import dev.m3.lab.progress.application.port.out.WorkloadBatchPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** BEFORE: read every work item once, aggregate bottom-up level by level. Same rules as the domain, in SQL. */
@Service
public class WorkloadBatchService implements RecalculateWorkloadUseCase {

    private final WorkloadBatchPort batch;

    public WorkloadBatchService(WorkloadBatchPort batch) {
        this.batch = batch;
    }

    @Override
    @Transactional
    public Outcome recalculateAll() {
        long read = batch.recalculateAll();
        return new Outcome(read, batch.rowsWritten());
    }

    @Override
    @Transactional
    public int startIncrementalFromBatch() {
        return batch.copyBatchToIncremental();
    }

    @Override
    @Transactional(readOnly = true)
    public long mismatches() {
        return batch.mismatches();
    }
}
