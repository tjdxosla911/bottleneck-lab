package dev.m3.lab.query.domain;

import java.util.List;

/**
 * What PostgreSQL reported for one execution.
 *
 * @param scans     node types that touched data, e.g. "Seq Scan on task", "Index Only Scan using idx_x"
 * @param rows      rows the top node returned
 * @param sharedHit / sharedRead  8 KB blocks found in / read into shared buffers
 */
public record PlanSummary(
        double executionMs,
        double planningMs,
        List<String> scans,
        long rows,
        long sharedHit,
        long sharedRead,
        List<String> planLines) {

    public long blocks() {
        return sharedHit + sharedRead;
    }
}
