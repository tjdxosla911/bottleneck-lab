package dev.m3.lab.pms.adapter.out.persistence;

import dev.m3.lab.pms.adapter.out.persistence.PmsEntities.*;
import dev.m3.lab.pms.application.port.out.PmsReadPort;
import dev.m3.lab.pms.application.port.out.PmsWritePort;
import dev.m3.lab.pms.domain.*;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.*;

@Component
class PmsPersistenceAdapter implements PmsReadPort, PmsWritePort {

    private static final List<String> TYPE_ORDER = List.of("REQ", "DES", "DEV", "TST", "DEF", "MIG", "DOC");

    private final PmsMemberRepository members;
    private final PmsWorkflowRepository workflows;
    private final PmsStepRepository steps;
    private final PmsTransitionRepository transitions;
    private final PmsTaskRepository tasks;
    private final PmsWorkItemRepository items;
    private final PmsHistoryRepository history;
    private final EntityManager em;

    PmsPersistenceAdapter(PmsMemberRepository members, PmsWorkflowRepository workflows, PmsStepRepository steps,
                          PmsTransitionRepository transitions, PmsTaskRepository tasks, PmsWorkItemRepository items,
                          PmsHistoryRepository history, EntityManager em) {
        this.members = members;
        this.workflows = workflows;
        this.steps = steps;
        this.transitions = transitions;
        this.tasks = tasks;
        this.items = items;
        this.history = history;
        this.em = em;
    }

    @Override
    public List<Member> members() {
        return members.findAll().stream()
                .map(m -> new Member(m.id, m.name, Role.valueOf(m.role)))
                .sorted(Comparator.comparing(Member::role).thenComparing(Member::id))
                .toList();
    }

    @Override
    public Map<String, Workflow> workflows() {
        Map<String, List<Step>> s = new HashMap<>();
        for (StepJpa e : steps.findAllByOrderByTypeAscSeqAsc()) {
            s.computeIfAbsent(e.type, k -> new ArrayList<>()).add(new Step(e.code, e.name, e.progress, e.seq));
        }
        Map<String, List<Transition>> t = new HashMap<>();
        for (TransitionJpa e : transitions.findAllByOrderByTypeAscSeqAsc()) {
            t.computeIfAbsent(e.type, k -> new ArrayList<>()).add(new Transition(e.id, e.fromCode, e.toCode,
                    TransitionKind.valueOf(e.kind), Role.valueOf(e.role), e.ownerOnly, e.label));
        }
        Map<String, Workflow> out = new LinkedHashMap<>();
        workflows.findAll().stream()
                .sorted(Comparator.comparingInt(w -> TYPE_ORDER.indexOf(w.type)))
                .forEach(w -> out.put(w.type, new Workflow(w.type, w.name, s.getOrDefault(w.type, List.of()),
                        t.getOrDefault(w.type, List.of()))));
        return out;
    }

    @Override
    public List<TaskRow> tasks() {
        return tasks.findAllByOrderBySortKeyAsc().stream().map(e -> new TaskRow(e.id, e.parentId, e.wbsCode, e.sortKey, e.name,
                e.weight == null ? null : e.weight.doubleValue(), e.plannedStart, e.plannedEnd)).toList();
    }

    @Override
    public List<WorkItem> items() {
        return items.findAll().stream().map(PmsPersistenceAdapter::toDomain).toList();
    }

    @Override
    public Optional<WorkItem> item(long id) {
        return items.findById(id).map(PmsPersistenceAdapter::toDomain);
    }

    private static WorkItem toDomain(WorkItemJpa e) {
        return new WorkItem(e.id, e.taskId, e.parentId, e.type, e.title, e.assigneeId, e.stepCode, e.rejected);
    }

    @Override
    public List<HistoryEntry> recentHistory(int limit) {
        return history.findAllByOrderByAtDescIdDesc(PageRequest.of(0, limit)).stream()
                .map(h -> new HistoryEntry(h.itemId, h.memberId, h.fromCode, h.toCode, h.kind, h.label, h.at)).toList();
    }

    @Override
    public boolean move(WorkItem before, WorkItem after) {
        return items.move(before.id(), before.step(), before.rejected(), after.step(), after.rejected()) == 1;
    }

    @Override
    public void record(HistoryEntry h) {
        history.save(history(h));
    }

    private static HistoryJpa history(HistoryEntry h) {
        HistoryJpa e = new HistoryJpa();
        e.itemId = h.itemId();
        e.memberId = h.memberId();
        e.fromCode = h.from();
        e.toCode = h.to();
        e.kind = h.kind();
        e.label = h.label();
        e.at = h.at();
        return e;
    }

    /** Two app instances share the DB; the advisory lock keeps their hourly resets from interleaving. */
    @Override
    public void replaceScenario(List<TaskRow> taskRows, List<WorkItem> itemRows, List<HistoryEntry> historyRows) {
        em.createNativeQuery("SELECT pg_advisory_xact_lock(11, 1)").getSingleResult();
        history.deleteAllInBatch();
        items.deleteAllInBatch();
        tasks.deleteAllInBatch();
        em.flush();
        for (TaskRow t : taskRows) {
            TaskJpa e = new TaskJpa();
            e.id = t.id();
            e.parentId = t.parentId();
            e.wbsCode = t.wbsCode();
            e.sortKey = t.sortKey();
            e.name = t.name();
            e.weight = t.weight() == null ? null : BigDecimal.valueOf(t.weight());
            e.plannedStart = t.start();
            e.plannedEnd = t.end();
            em.persist(e);
        }
        em.flush();
        for (WorkItem i : itemRows) {
            WorkItemJpa e = new WorkItemJpa();
            e.id = i.id();
            e.taskId = i.taskId();
            e.parentId = i.parentId();
            e.type = i.type();
            e.title = i.title();
            e.assigneeId = i.assigneeId();
            e.stepCode = i.step();
            e.rejected = i.rejected();
            em.persist(e);
        }
        historyRows.forEach(h -> em.persist(history(h)));
        em.flush();
    }
}
