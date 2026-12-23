package dev.m3.lab.progress.domain;

import dev.m3.lab.progress.domain.ProgressResult.Measured;
import dev.m3.lab.progress.domain.ProgressResult.NotMeasured;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Plain JUnit: the rules run without Spring or a database. Same WBS as the V8 seed, project 1. */
class ProgressCalculatorTest {

    static final StatusMapping MAPPING = new StatusMapping(Map.of(
            "대기", StatusCategory.TODO, "진행", StatusCategory.IN_PROGRESS,
            "완료", StatusCategory.DONE, "완료됨", StatusCategory.DONE));
    static final ProgressPolicy EQUAL = new ProgressPolicy(1, Weighting.EQUAL, true, "");
    static final ProgressPolicy HOURS = new ProgressPolicy(2, Weighting.PLANNED_HOURS, true, "");

    static final List<WbsNode> WBS = List.of(
            node(1, null, "시스템 구축", null, null, null),
            node(2, 1L, "분석", null, null, null),
            node(3, 2L, "요구사항 정의", "완료", 100, 40.0),
            node(4, 2L, "현행 분석", "완료됨", 70, 24.0),
            node(5, 1L, "설계", null, null, null),
            node(6, 5L, "화면 설계", "진행", 60, 80.0),
            node(7, 5L, "DB 설계", "진행", 40, null),
            node(8, 5L, "API 설계", "대기", 0, 32.0),
            node(9, 1L, "개발", null, null, null),
            node(10, 9L, "공통 모듈", "진행", 30, 120.0),
            node(11, 9L, "업무 화면", "진행", null, 200.0),
            node(12, 9L, "배치", "보류", 20, 60.0),
            node(13, 9L, "인터페이스", "대기", 0, 48.0),
            node(14, 1L, "테스트", null, null, null),
            node(15, 14L, "단위 테스트", "대기", 0, 40.0),
            node(16, 14L, "통합 테스트", "대기", 0, 60.0));

    static WbsNode node(long id, Long parent, String name, String status, Integer progress, Double hours) {
        return new WbsNode(id, parent, String.valueOf(id), String.format("%04d", id), name, status, progress, hours);
    }

    @Test
    void a_renamed_done_status_still_counts_as_done() {
        assertThat(ProgressCalculator.leaf(WBS.get(3), MAPPING, HOURS)).isEqualTo(new Measured(100, 24, 0));
    }

    @Test
    void empty_inputs_become_reasons() {
        assertThat(ProgressCalculator.leaf(WBS.get(6), MAPPING, HOURS)).isEqualTo(new NotMeasured("계획 공수 입력 필요", 1));
        assertThat(ProgressCalculator.leaf(WBS.get(10), MAPPING, HOURS)).isEqualTo(new NotMeasured("진척률 입력 필요", 1));
        assertThat(ProgressCalculator.leaf(WBS.get(11), MAPPING, HOURS)).isEqualTo(new NotMeasured("상태 '보류'의 분류 지정 필요", 1));
    }

    @Test
    void the_policy_changes_the_number_and_the_count_stays_visible() {
        Measured byHours = (Measured) ProgressCalculator.tree(WBS, MAPPING, HOURS).get(1L);
        Measured equal = (Measured) ProgressCalculator.tree(WBS, MAPPING, EQUAL).get(1L);
        assertThat(byHours.percent()).isEqualTo(33.3);
        assertThat(byHours.unmeasured()).isEqualTo(3);
        assertThat(equal.percent()).isEqualTo(37.1);
        assertThat(equal.unmeasured()).isEqualTo(2);   // planned hours are not needed when every child counts the same
    }

    @Test
    void the_hardcoded_calculation_returns_a_quiet_wrong_number() {
        assertThat(HardcodedProgressCalculator.tree(WBS).get(1L)).isEqualTo(21.7);
    }

    @Test
    void a_parent_with_nothing_measurable_says_so() {
        ProgressResult r = ProgressCalculator.rollup(List.of(new NotMeasured("x", 1), new NotMeasured("y", 2)), HOURS);
        assertThat(r).isEqualTo(new NotMeasured("하위 업무 모두 계산 대기", 3));
    }
}
