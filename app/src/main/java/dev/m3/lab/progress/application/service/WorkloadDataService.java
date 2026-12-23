package dev.m3.lab.progress.application.service;

import dev.m3.lab.progress.application.port.in.ManageWorkloadDataUseCase;
import dev.m3.lab.progress.application.port.out.WorkloadDataPort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WorkloadDataService implements ManageWorkloadDataUseCase {

    private final WorkloadDataPort port;

    public WorkloadDataService(WorkloadDataPort port) {
        this.port = port;
    }

    @Override
    public Size reseed(int min, int max) {
        if (min < 0 || max < min || max > 100) {
            throw new IllegalArgumentException("need 0 <= min <= max <= 100");
        }
        port.reseed(min, max);
        return size();
    }

    @Override
    public Size size() {
        return new Size(port.leafTasks(), port.workItems());
    }

    @Override
    public long taskOf(long itemId) {
        return port.taskOf(itemId);
    }

    @Override
    public List<Long> itemsOfTask(long taskId) {
        return port.itemsOfTask(taskId);
    }

    @Override
    public List<Long> itemsUnder(long parentNodeId) {
        return port.itemsUnder(parentNodeId);
    }
}
