package dev.m3.lab.excel.application.service;

import dev.m3.lab.excel.application.port.in.TaskSummaryQuery;
import dev.m3.lab.excel.application.port.out.CountTasksPort;
import dev.m3.lab.excel.domain.TaskStatus;
import org.springframework.stereotype.Service;

@Service
public class TaskSummaryService implements TaskSummaryQuery {

    private final CountTasksPort countTasks;

    public TaskSummaryService(CountTasksPort countTasks) {
        this.countTasks = countTasks;
    }

    @Override
    public long countInProgress(long projectId) {
        return countTasks.count(projectId, TaskStatus.IN_PROGRESS);
    }
}
