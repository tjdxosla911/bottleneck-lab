package dev.m3.lab.excel.domain;

import java.time.LocalDate;

/** One line of the task export. A flat read model: no identity, no behavior. */
public record TaskRow(
        Long id,
        String department,
        String projectName,
        String wbsCode,
        String name,
        String assignee,
        TaskStatus status,
        LocalDate plannedStart,
        LocalDate plannedEnd,
        Integer progress) {
}
