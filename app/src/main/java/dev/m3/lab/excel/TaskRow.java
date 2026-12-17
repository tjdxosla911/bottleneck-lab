package dev.m3.lab.excel;

import dev.m3.lab.pms.TaskStatus;

import java.time.LocalDate;

/** Flat projection for the export: no entity, no persistence context, no lazy loading. */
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
