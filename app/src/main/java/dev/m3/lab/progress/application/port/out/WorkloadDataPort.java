package dev.m3.lab.progress.application.port.out;

import java.util.List;

public interface WorkloadDataPort {

    void reseed(int min, int max);

    long leafTasks();

    long workItems();

    long taskOf(long itemId);

    List<Long> itemsOfTask(long taskId);

    List<Long> itemsUnder(long parentNodeId);
}
