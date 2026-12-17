package dev.m3.lab.excel.application.port.out;

import dev.m3.lab.excel.domain.TaskStatus;

public interface CountTasksPort {
    long count(long projectId, TaskStatus status);
}
