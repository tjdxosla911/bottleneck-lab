package dev.m3.lab.progress.application.port.out;

/** Set-based full recalculation: one GROUP BY per tree level, no per-task queries. */
public interface WorkloadBatchPort {

    long recalculateAll();

    int rowsWritten();

    int copyBatchToIncremental();

    long mismatches();
}
