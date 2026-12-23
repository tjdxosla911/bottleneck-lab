package dev.m3.lab.progress.application.port.in;

import java.util.List;

/** Benchmark support for the scale run: rebuild the linked work items, and look up ids the runner needs. */
public interface ManageWorkloadDataUseCase {

    record Size(long tasks, long workItems) { }

    /** Each task gets min..max work items (deterministic), as described in seed-workload.sql. */
    Size reseed(int min, int max);

    Size size();

    long taskOf(long itemId);

    List<Long> itemsOfTask(long taskId);

    /** Work items of every task directly under one parent node: a "hot" group for the contention run. */
    List<Long> itemsUnder(long parentNodeId);
}
