package dev.m3.lab.progress.domain;

import dev.m3.lab.progress.domain.ProgressResult.Measured;
import dev.m3.lab.progress.domain.ProgressResult.NotMeasured;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static dev.m3.lab.progress.domain.DemoWbs.EQUAL;
import static dev.m3.lab.progress.domain.DemoWbs.HOURS;
import static dev.m3.lab.progress.domain.DemoWbs.MAPPING;
import static dev.m3.lab.progress.domain.DemoWbs.NODES;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

/** Plain JUnit: the rules run without Spring or a database. Same WBS as the V8/V9 seed, project 1. */
class ProgressCalculatorTest {

    @Test
    void a_renamed_done_status_still_counts_as_done() {
        assertThat(ProgressCalculator.leaf(NODES.get(3), MAPPING, HOURS)).isEqualTo(new Measured(100, 24, 0));
    }

    @Test
    void empty_inputs_become_reasons() {
        assertThat(ProgressCalculator.leaf(NODES.get(6), MAPPING, HOURS)).isEqualTo(new NotMeasured("계획 공수 입력 필요", 1));
        assertThat(ProgressCalculator.leaf(NODES.get(10), MAPPING, HOURS)).isEqualTo(new NotMeasured("진척률 입력 필요", 1));
        assertThat(ProgressCalculator.leaf(NODES.get(11), MAPPING, HOURS)).isEqualTo(new NotMeasured("상태 '보류'의 분류 지정 필요", 1));
    }

    @Test
    void the_policy_changes_the_number_and_the_count_stays_visible() {
        Measured byHours = (Measured) ProgressCalculator.tree(NODES, MAPPING, HOURS).get(1L);
        Measured equal = (Measured) ProgressCalculator.tree(NODES, MAPPING, EQUAL).get(1L);
        assertThat(byHours.percent()).isEqualTo(33.3);
        assertThat(byHours.unmeasured()).isEqualTo(3);
        assertThat(equal.percent()).isEqualTo(37.1);
        assertThat(equal.unmeasured()).isEqualTo(2);   // planned hours are not needed when every child counts the same
    }

    @Test
    void the_hardcoded_calculation_returns_a_quiet_number_at_every_level() {
        Map<Long, Double> before = HardcodedProgressCalculator.tree(NODES);
        assertThat(before).contains(entry(2L, 85.0), entry(5L, 30.0), entry(9L, 12.0), entry(14L, 0.0), entry(1L, 27.8));
    }

    @Test
    void the_hardcoded_calculation_uses_each_parents_own_weight_not_the_sum_below_it() {
        // Same children, so 분석 stays 85.0; only its own weight changes (20 -> 60), and with it the total.
        List<WbsNode> heavier = new ArrayList<>(NODES);
        heavier.set(1, DemoWbs.node(2, 1L, "분석", null, null, null, 60.0));
        Map<Long, Double> before = HardcodedProgressCalculator.tree(heavier);
        assertThat(before.get(2L)).isEqualTo(85.0);
        // (85×60 + 30×20 + 12×40 + 0×20) ÷ 140 = 6180 ÷ 140 = 44.14…
        assertThat(before.get(1L)).isEqualTo(44.1);
    }

    @Test
    void the_hardcoded_calculation_answers_zero_when_no_child_has_a_weight() {
        List<WbsNode> nodes = List.of(
                DemoWbs.node(1, null, "p", null, null, null, null),
                DemoWbs.node(2, 1L, "a", "진행", 80, null, null));
        assertThat(HardcodedProgressCalculator.tree(nodes).get(1L)).isEqualTo(0.0);
    }

    @Test
    void a_parent_with_nothing_measurable_says_so() {
        ProgressResult r = ProgressCalculator.rollup(List.of(new NotMeasured("x", 1), new NotMeasured("y", 2)), HOURS);
        assertThat(r).isEqualTo(new NotMeasured("하위 업무 모두 계산 대기", 3));
    }
}
