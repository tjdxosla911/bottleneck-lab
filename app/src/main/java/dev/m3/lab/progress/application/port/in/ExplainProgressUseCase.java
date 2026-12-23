package dev.m3.lab.progress.application.port.in;

/** One project calculated by the hardcoded BEFORE code and by every published policy, row by row. */
public interface ExplainProgressUseCase {

    ProgressReport explain(long projectId);
}
