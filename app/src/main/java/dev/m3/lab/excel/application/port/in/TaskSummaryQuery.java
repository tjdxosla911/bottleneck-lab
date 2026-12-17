package dev.m3.lab.excel.application.port.in;

/** A light, ordinary screen. Used to measure how much the exports hurt everyone else. */
public interface TaskSummaryQuery {
    long countInProgress(long projectId);
}
