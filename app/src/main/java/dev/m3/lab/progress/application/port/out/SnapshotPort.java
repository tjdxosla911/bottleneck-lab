package dev.m3.lab.progress.application.port.out;

import dev.m3.lab.progress.domain.ProgressResult;

import java.time.LocalDate;
import java.util.Map;

public interface SnapshotPort {

    /** Upsert on (node_id, base_date). @return rows written */
    int saveAll(Map<Long, ProgressResult> results, LocalDate baseDate, int policyVersion);

    void save(long nodeId, ProgressResult result, LocalDate baseDate, int policyVersion);
}
