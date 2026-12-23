package dev.m3.lab.progress.application.port.in;

import dev.m3.lab.progress.domain.ProgressPolicy;
import dev.m3.lab.progress.domain.ProgressResult;

import java.util.List;
import java.util.Map;

public record ProgressReport(String projectName, int activePolicy, List<ProgressPolicy> policies, List<Row> rows) {

    /** @param category empty when the status name has no category yet */
    public record Row(long id, int depth, String code, String name, boolean leaf, String statusName, String category,
                      Integer progress, Double plannedHours, Double manualWeight, double before, Map<Integer, ProgressResult> byPolicy) {
    }

    public Row root() {
        return rows.getFirst();
    }
}
