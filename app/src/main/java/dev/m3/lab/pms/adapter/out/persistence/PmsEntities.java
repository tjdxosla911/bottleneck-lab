package dev.m3.lab.pms.adapter.out.persistence;

import jakarta.persistence.*;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/** JPA mappings for the mini PMS. Package-private: nothing outside the adapter sees them. */
final class PmsEntities {

    private PmsEntities() { }

    @Entity(name = "PmsMemberJpa")
    @Table(name = "pms_member")
    static class MemberJpa {
        @Id String id;
        String name;
        String role;
    }

    @Entity(name = "PmsWorkflowJpa")
    @Table(name = "pms_workflow")
    static class WorkflowJpa {
        @Id String type;
        String name;
    }

    static class StepKey implements Serializable {
        String type;
        String code;

        @Override public boolean equals(Object o) {
            return o instanceof StepKey k && Objects.equals(type, k.type) && Objects.equals(code, k.code);
        }

        @Override public int hashCode() {
            return Objects.hash(type, code);
        }
    }

    @Entity(name = "PmsStepJpa")
    @Table(name = "pms_step")
    @IdClass(StepKey.class)
    static class StepJpa {
        @Id String type;
        @Id String code;
        String name;
        int progress;
        int seq;
    }

    @Entity(name = "PmsTransitionJpa")
    @Table(name = "pms_transition")
    static class TransitionJpa {
        @Id String id;
        String type;
        @Column(name = "from_code") String fromCode;
        @Column(name = "to_code") String toCode;
        String kind;
        String role;
        @Column(name = "owner_only") boolean ownerOnly;
        String label;
        int seq;
    }

    @Entity(name = "PmsTaskJpa")
    @Table(name = "pms_task")
    static class TaskJpa {
        @Id Long id;
        @Column(name = "parent_id") Long parentId;
        @Column(name = "wbs_code") String wbsCode;
        @Column(name = "sort_key") String sortKey;
        String name;
        BigDecimal weight;
        @Column(name = "planned_start") LocalDate plannedStart;
        @Column(name = "planned_end") LocalDate plannedEnd;
    }

    @Entity(name = "PmsWorkItemJpa")
    @Table(name = "pms_work_item")
    static class WorkItemJpa {
        @Id Long id;
        @Column(name = "task_id") Long taskId;
        @Column(name = "parent_id") Long parentId;
        String type;
        String title;
        @Column(name = "assignee_id") String assigneeId;
        @Column(name = "step_code") String stepCode;
        boolean rejected;
        long version;
    }

    @Entity(name = "PmsHistoryJpa")
    @Table(name = "pms_history")
    static class HistoryJpa {
        @Id @GeneratedValue(strategy = GenerationType.IDENTITY) Long id;
        @Column(name = "item_id") long itemId;
        @Column(name = "member_id") String memberId;
        @Column(name = "from_code") String fromCode;
        @Column(name = "to_code") String toCode;
        String kind;
        String label;
        LocalDateTime at;
    }
}
