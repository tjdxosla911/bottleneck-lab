package dev.m3.lab.pms.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TraceTest {

    private static WorkItem item(long id, long task, Long parent, String type) {
        return new WorkItem(id, task, parent, type, "t", "kim", "X", false);
    }

    @Test
    void chain_goes_requirement_design_development_test_migration_deliverable() {
        assertThat(Trace.allows(null, "REQ")).isTrue();
        assertThat(Trace.allows("REQ", "DES")).isTrue();
        assertThat(Trace.allows("TST", "MIG")).isTrue();
        assertThat(Trace.allows("MIG", "DOC")).isTrue();
        assertThat(Trace.allows("TST", "DEF")).isTrue();
        assertThat(Trace.allows(null, "DEV")).isFalse();
        assertThat(Trace.allows("REQ", "DEV")).isFalse();
        assertThat(Trace.allows("DEV", "DEF")).isFalse();
    }

    @Test
    void check_rejects_skipped_levels_and_cross_task_links() {
        Trace.check(List.of(item(1, 1, null, "REQ"), item(2, 1, 1L, "DES")));
        assertThatThrownBy(() -> Trace.check(List.of(item(1, 1, null, "REQ"), item(2, 1, 1L, "DEV"))))
                .hasMessageContaining("DEV cannot sit under REQ");
        assertThatThrownBy(() -> Trace.check(List.of(item(1, 1, null, "REQ"), item(2, 2, 1L, "DES"))))
                .hasMessageContaining("same task");
    }
}
