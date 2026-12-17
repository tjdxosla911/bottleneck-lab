package dev.m3.lab.excel;

import dev.m3.lab.pms.TaskStatus;

import java.time.LocalDate;

public record ExportCondition(
        String department,
        TaskStatus status,
        String assignee,
        LocalDate endFrom,
        LocalDate endTo) {
}
