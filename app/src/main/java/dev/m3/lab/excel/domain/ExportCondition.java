package dev.m3.lab.excel.domain;

import java.time.LocalDate;

/** Search filters of the export screen. Null means "no filter". */
public record ExportCondition(
        String department,
        TaskStatus status,
        String assignee,
        LocalDate endFrom,
        LocalDate endTo) {

    public ExportCondition {
        if (endFrom != null && endTo != null && endFrom.isAfter(endTo)) {
            throw new IllegalArgumentException("endFrom must not be after endTo");
        }
    }
}
