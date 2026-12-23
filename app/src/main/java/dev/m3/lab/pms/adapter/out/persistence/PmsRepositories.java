package dev.m3.lab.pms.adapter.out.persistence;

import dev.m3.lab.pms.adapter.out.persistence.PmsEntities.*;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

interface PmsMemberRepository extends JpaRepository<MemberJpa, String> { }

interface PmsWorkflowRepository extends JpaRepository<WorkflowJpa, String> { }

interface PmsStepRepository extends JpaRepository<StepJpa, StepKey> {
    List<StepJpa> findAllByOrderByTypeAscSeqAsc();
}

interface PmsTransitionRepository extends JpaRepository<TransitionJpa, String> {
    List<TransitionJpa> findAllByOrderByTypeAscSeqAsc();
}

interface PmsTaskRepository extends JpaRepository<TaskJpa, Long> {
    List<TaskJpa> findAllByOrderBySortKeyAsc();
}

interface PmsWorkItemRepository extends JpaRepository<WorkItemJpa, Long> {

    /** Compare-and-set on the state the rules were checked against: a concurrent move makes this update 0 rows. */
    @Modifying(clearAutomatically = true)
    @Query("""
            update PmsWorkItemJpa i set i.stepCode = :toStep, i.rejected = :toRejected, i.version = i.version + 1
            where i.id = :id and i.stepCode = :fromStep and i.rejected = :fromRejected""")
    int move(long id, String fromStep, boolean fromRejected, String toStep, boolean toRejected);
}

interface PmsHistoryRepository extends JpaRepository<HistoryJpa, Long> {
    List<HistoryJpa> findAllByOrderByAtDescIdDesc(Pageable page);
}
