package dev.m3.lab.pms.domain;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkflowTest {

    private static final Workflow DEF = new Workflow("DEF", "결함",
            List.of(new Step("OPEN", "등록", 0, 1), new Step("FIXING", "조치중", 40, 2), new Step("FIXED", "조치완료", 80, 3),
                    new Step("VERIFIED", "확인", 90, 4), new Step("CLOSED", "종료", 100, 5)),
            List.of(new Transition("fixed", "FIXING", "FIXED", TransitionKind.FORWARD, Role.ASSIGNEE, true, "조치 완료"),
                    new Transition("verify", "FIXED", "VERIFIED", TransitionKind.FORWARD, Role.REVIEWER, false, "확인"),
                    new Transition("hold", "FIXED", null, TransitionKind.REJECT, Role.REVIEWER, false, "반려 · 유지"),
                    new Transition("resubmit", "FIXED", null, TransitionKind.RESUBMIT, Role.ASSIGNEE, true, "재제출"),
                    new Transition("redo", "VERIFIED", "FIXING", TransitionKind.REJECT, Role.PM, false, "반려 · 조치중으로")));

    private static final Member KIM = new Member("kim", "김", Role.ASSIGNEE);
    private static final Member LEE = new Member("lee", "이", Role.ASSIGNEE);
    private static final Member PARK = new Member("park", "박", Role.REVIEWER);
    private static final Member CHOI = new Member("choi", "최", Role.PM);

    private static WorkItem at(String step, boolean rejected) {
        return new WorkItem(1, 1, null, "DEF", "결함", "kim", step, rejected);
    }

    @Test
    void forward_moves_and_progress_follows_the_step() {
        WorkItem moved = DEF.apply(at("FIXING", false), KIM, "fixed");
        assertThat(moved.step()).isEqualTo("FIXED");
        assertThat(DEF.progressOf(moved)).isEqualTo(80);
    }

    @Test
    void role_and_owner_are_checked_by_the_domain() {
        assertThatThrownBy(() -> DEF.apply(at("FIXED", false), KIM, "verify")).hasMessageContaining("검토자만");
        assertThatThrownBy(() -> DEF.apply(at("FIXING", false), LEE, "fixed")).hasMessageContaining("본인이 담당한");
    }

    @Test
    void reject_back_lowers_progress_to_that_step() {
        WorkItem back = DEF.apply(at("VERIFIED", false), CHOI, "redo");
        assertThat(back.step()).isEqualTo("FIXING");
        assertThat(DEF.progressOf(back)).isEqualTo(40);
    }

    @Test
    void reject_in_place_keeps_the_step_and_blocks_until_resubmitted() {
        WorkItem held = DEF.apply(at("FIXED", false), PARK, "hold");
        assertThat(held.step()).isEqualTo("FIXED");
        assertThat(held.rejected()).isTrue();
        assertThat(DEF.progressOf(held)).isEqualTo(80);
        assertThatThrownBy(() -> DEF.apply(held, PARK, "verify")).hasMessageContaining("재제출");
        WorkItem again = DEF.apply(held, KIM, "resubmit");
        assertThat(again.rejected()).isFalse();
        assertThat(DEF.apply(again, PARK, "verify").step()).isEqualTo("VERIFIED");
    }

    @Test
    void resubmit_only_when_rejected_and_only_from_the_current_step() {
        assertThatThrownBy(() -> DEF.apply(at("FIXED", false), KIM, "resubmit")).hasMessageContaining("반려된 업무만");
        assertThatThrownBy(() -> DEF.apply(at("OPEN", false), PARK, "verify")).hasMessageContaining("현재 단계");
    }

    @Test
    void planned_progress_counts_business_days() {
        // Mon 2027-01-04 .. Fri 2027-01-15 = 10 business days; on Fri 2027-01-08, 5 have passed.
        Schedule s = new Schedule(LocalDate.of(2027, 1, 4), LocalDate.of(2027, 1, 15));
        assertThat(s.plannedPercent(LocalDate.of(2027, 1, 8))).isEqualTo(50.0);
        assertThat(s.plannedPercent(LocalDate.of(2027, 1, 9))).isEqualTo(50.0); // Saturday adds nothing
        assertThat(s.lagDays(50, 30)).isEqualTo(2);
        assertThat(BusinessCalendar.isBusinessDay(LocalDate.of(2027, 3, 1))).isFalse();
    }
}
