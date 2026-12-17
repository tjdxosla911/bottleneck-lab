package dev.m3.lab.query.domain;

public record Comparison(QueryCase queryCase, PlanSummary before, PlanSummary after) {

    /** How many times faster AFTER is, by median execution time. */
    public double speedup() {
        return after.executionMs() <= 0 ? 0 : before.executionMs() / after.executionMs();
    }
}
