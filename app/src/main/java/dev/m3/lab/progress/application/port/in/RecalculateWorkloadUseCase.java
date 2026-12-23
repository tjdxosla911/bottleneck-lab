package dev.m3.lab.progress.application.port.in;

/** BEFORE: the full recalculation, run by the nightly batch or by hand, never on save. */
public interface RecalculateWorkloadUseCase {

    Outcome recalculateAll();

    /** Lab setup: start the AFTER table from a full recalculation. */
    int startIncrementalFromBatch();

    /** Rows where AFTER and the latest full recalculation differ at 6 decimals. */
    long mismatches();

    record Outcome(long itemsRead, int rowsWritten) { }
}
