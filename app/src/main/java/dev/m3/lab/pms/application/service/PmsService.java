package dev.m3.lab.pms.application.service;

import dev.m3.lab.pms.application.port.in.MoveWorkItemUseCase;
import dev.m3.lab.pms.application.port.in.ViewProjectUseCase;
import dev.m3.lab.pms.application.port.out.PmsReadPort;
import dev.m3.lab.pms.application.port.out.PmsReadPort.HistoryEntry;
import dev.m3.lab.pms.application.port.out.PmsReadPort.TaskRow;
import dev.m3.lab.pms.application.port.out.PmsWritePort;
import dev.m3.lab.pms.application.service.ProjectCalculator.Figures;
import dev.m3.lab.pms.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PmsService implements ViewProjectUseCase, MoveWorkItemUseCase {

    private final PmsReadPort read;
    private final PmsWritePort write;
    private final PmsClock clock;

    public PmsService(PmsReadPort read, PmsWritePort write, PmsClock clock) {
        this.read = read;
        this.write = write;
        this.clock = clock;
    }

    @Override
    @Transactional(readOnly = true)
    public Dashboard view(String memberId) {
        LocalDate today = clock.today();
        List<Member> members = read.members();
        Map<String, Member> byId = members.stream().collect(Collectors.toMap(Member::id, Function.identity()));
        Member me = byId.getOrDefault(memberId, members.getFirst());
        Map<String, Workflow> workflows = read.workflows();
        List<TaskRow> tasks = read.tasks();
        List<WorkItem> items = read.items();
        Map<Long, Figures> fig = ProjectCalculator.compute(tasks, items, workflows, today);

        Map<Long, List<WorkItem>> itemsByTask = items.stream().sorted(Comparator.comparingLong(WorkItem::id))
                .collect(Collectors.groupingBy(WorkItem::taskId, LinkedHashMap::new, Collectors.toList()));
        Set<Long> parents = tasks.stream().map(TaskRow::parentId).filter(Objects::nonNull).collect(Collectors.toSet());

        List<Row> rows = new ArrayList<>();
        int delayed = 0;
        for (TaskRow t : tasks) {
            Figures f = fig.get(t.id());
            boolean leaf = !parents.contains(t.id());
            if (leaf && f.lagDays() > 0) delayed++;
            List<ItemView> views = new ArrayList<>();
            List<WorkItem> linked = itemsByTask.getOrDefault(t.id(), List.of());
            walk(linked, null, t.depth(), "t" + t.id(), me, workflows, byId, views);
            rows.add(new Row(t.id(), "t" + t.id(), t.parentId() == null ? null : "t" + t.parentId(), t.depth(),
                    t.wbsCode(), t.name(), f.start(), f.end(), f.planned(), f.actual(), f.lagDays(), leaf,
                    !leaf || !linked.isEmpty(), views));
        }
        Figures root = fig.get(ProjectCalculator.rootId(tasks));
        Double spi = root.planned() == 0 ? null : root.actual() / root.planned();
        int rejected = (int) items.stream().filter(WorkItem::rejected).count();
        Kpi kpi = new Kpi(root.planned(), root.actual(), spi, delayed, items.size(), rejected);

        Map<Long, String> titles = items.stream().collect(Collectors.toMap(WorkItem::id, WorkItem::title));
        Map<String, String> stepNames = new HashMap<>();
        workflows.values().forEach(w -> w.steps().forEach(s -> stepNames.put(w.type() + ":" + s.code(), s.name())));
        Map<Long, String> typeOf = items.stream().collect(Collectors.toMap(WorkItem::id, WorkItem::type));
        List<History> history = read.recentHistory(12).stream().map(h -> {
            String type = typeOf.getOrDefault(h.itemId(), "");
            return new History(h.at(), byId.containsKey(h.memberId()) ? byId.get(h.memberId()).name() : h.memberId(),
                    titles.getOrDefault(h.itemId(), "#" + h.itemId()),
                    stepNames.getOrDefault(type + ":" + h.from(), h.from()), stepNames.getOrDefault(type + ":" + h.to(), h.to()),
                    h.kind(), h.label());
        }).toList();

        List<WorkflowView> wf = workflows.values().stream().map(w -> new WorkflowView(w.name(),
                w.steps().stream().map(s -> new StepView(s.name(), s.progress(), "todo")).toList(),
                w.transitions().stream().map(tr -> new TransitionView(w.step(tr.from()).name(),
                        tr.stays() ? w.step(tr.from()).name() + " (유지)" : w.step(tr.to()).name(),
                        tr.kind().name(), tr.role().label(), tr.ownerOnly(), tr.label())).toList())).toList();

        return new Dashboard(me, members, today, kpi, rows, history, wf);
    }

    /** Depth-first over the trace tree, so each item is listed right under the item it traces to. */
    private static void walk(List<WorkItem> linked, Long parent, int depth, String parentNode, Member me,
                             Map<String, Workflow> workflows, Map<String, Member> byId, List<ItemView> out) {
        for (WorkItem i : linked) {
            if (!Objects.equals(i.parentId(), parent)) continue;
            boolean kids = linked.stream().anyMatch(x -> Objects.equals(x.parentId(), i.id()));
            out.add(itemView(i, me, workflows.get(i.type()), byId, depth + 1, parentNode, kids));
            walk(linked, i.id(), depth + 1, "i" + i.id(), me, workflows, byId, out);
        }
    }

    private static ItemView itemView(WorkItem i, Member me, Workflow w, Map<String, Member> byId,
                                     int depth, String parentNode, boolean hasChildren) {
        int current = w.step(i.step()).seq();
        List<StepView> steps = w.steps().stream().map(s -> new StepView(s.name(), s.progress(),
                s.seq() < current ? "done" : s.seq() == current ? "current" : "todo")).toList();
        List<Action> actions = w.from(i).stream().map(t -> {
            Optional<String> no = w.denial(i, me, t);
            return new Action(t.id(), t.label(), t.kind().name(), no.isEmpty(), no.orElse(null));
        }).toList();
        Member a = byId.get(i.assigneeId());
        return new ItemView(i.id(), "i" + i.id(), parentNode, depth, hasChildren, i.type(), w.name(), i.title(), a == null ? i.assigneeId() : a.name(), me.id().equals(i.assigneeId()),
                i.rejected(), w.progressOf(i), steps, actions);
    }

    @Override
    @Transactional
    public Moved move(long itemId, String memberId, String transitionId) {
        WorkItem item = read.item(itemId).orElseThrow(() -> new TransitionDenied("업무가 없습니다. 데모가 초기화되었을 수 있습니다"));
        Member me = read.members().stream().filter(m -> m.id().equals(memberId)).findFirst()
                .orElseThrow(() -> new TransitionDenied("알 수 없는 사용자입니다"));
        Map<String, Workflow> workflows = read.workflows();
        Workflow w = workflows.get(item.type());
        List<TaskRow> tasks = read.tasks();
        LocalDate today = clock.today();
        Map<Long, Figures> before = ProjectCalculator.compute(tasks, read.items(), workflows, today);

        WorkItem after = w.apply(item, me, transitionId);
        if (!write.move(item, after)) {
            throw new TransitionDenied("다른 사용자가 먼저 처리했습니다. 새로 고친 뒤 다시 시도해 주세요");
        }
        Transition t = w.transitions().stream().filter(x -> x.id().equals(transitionId)).findFirst().orElseThrow();
        write.record(new HistoryEntry(item.id(), me.id(), item.step(), after.step(), t.kind().name(), t.label(), clock.now()));

        Map<Long, Figures> now = ProjectCalculator.compute(tasks, read.items(), workflows, today);
        long root = ProjectCalculator.rootId(tasks);
        String taskName = tasks.stream().filter(x -> x.id() == item.taskId()).map(TaskRow::name).findFirst().orElse("");
        return new Moved(item.title(), t.label(), w.step(item.step()).name(),
                w.step(after.step()).name() + (after.rejected() ? " (반려)" : ""), taskName,
                before.get(item.taskId()).actual(), now.get(item.taskId()).actual(),
                before.get(root).actual(), now.get(root).actual());
    }
}
