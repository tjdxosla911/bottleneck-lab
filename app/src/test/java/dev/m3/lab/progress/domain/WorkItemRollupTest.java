package dev.m3.lab.progress.domain;

import dev.m3.lab.progress.domain.WorkItemRollup.Child;
import dev.m3.lab.progress.domain.WorkItemRollup.Item;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WorkItemRollupTest {

    private static Item on(Integer p) {
        return new Item(p == null ? null : BigDecimal.valueOf(p), true);
    }

    @Test
    void task_is_the_plain_average_of_active_items_with_not_started_as_zero() {
        // (100 + 50 + 0) / 3, the empty one stays in the count
        assertThat(WorkItemRollup.task(List.of(on(100), on(50), on(null)))).isEqualByComparingTo("50.000000");
    }

    @Test
    void inactive_items_leave_both_sum_and_count() {
        var items = List.of(on(100), on(0), new Item(BigDecimal.valueOf(90), false));
        assertThat(WorkItemRollup.task(items)).isEqualByComparingTo("50.000000");
    }

    @Test
    void no_active_item_gives_zero() {
        assertThat(WorkItemRollup.task(List.of())).isEqualByComparingTo("0");
        assertThat(WorkItemRollup.task(List.of(new Item(BigDecimal.TEN, false)))).isEqualByComparingTo("0");
    }

    @Test
    void six_decimals_half_up() {
        assertThat(WorkItemRollup.task(List.of(on(100), on(0), on(0))).toPlainString()).isEqualTo("33.333333");
        assertThat(WorkItemRollup.task(List.of(on(100), on(100), on(0))).toPlainString()).isEqualTo("66.666667");
    }

    @Test
    void parent_uses_manual_weights_and_zero_weight_sum_gives_zero() {
        var children = List.of(new Child(BigDecimal.valueOf(3), new BigDecimal("100")),
                               new Child(BigDecimal.ONE, new BigDecimal("0")));
        assertThat(WorkItemRollup.parent(children)).isEqualByComparingTo("75.000000");
        var weightless = List.of(new Child(null, new BigDecimal("80")), new Child(BigDecimal.ZERO, new BigDecimal("40")));
        assertThat(WorkItemRollup.parent(weightless)).isEqualByComparingTo("0");
    }
}
