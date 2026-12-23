package dev.m3.lab.progress.application.port.in;

/** The nightly batch: recalculates a whole project into today's snapshot, correcting anything missed in the day. */
public interface RebuildSnapshotUseCase {

    RecalculateProgressUseCase.Outcome rebuild(long projectId);
}
