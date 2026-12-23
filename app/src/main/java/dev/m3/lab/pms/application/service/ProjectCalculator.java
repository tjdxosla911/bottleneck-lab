package dev.m3.lab.pms.application.service;

import dev.m3.lab.pms.application.port.out.PmsReadPort.TaskRow;
import dev.m3.lab.pms.domain.Rollup;
import dev.m3.lab.pms.domain.Schedule;
import dev.m3.lab.pms.domain.WorkItem;
import dev.m3.lab.pms.domain.Workflow;

import java.time.LocalDate;
import java.util.*;

/** Planned and actual progress for every task, bottom-up. Small trees: recomputed per request. */
final class ProjectCalculator {

    record Figures(double planned, double actual, int lagDays, LocalDate start, LocalDate end) { }

    private ProjectCalculator() { }

    static Map<Long, Figures> compute(List<TaskRow> tasks, List<WorkItem> items, Map<String, Workflow> workflows, LocalDate today) {
        Map<Long, List<TaskRow>> children = new HashMap<>();
        Map<Long, List<Integer>> progress = new HashMap<>();
        for (TaskRow t : tasks) if (t.parentId() != null) children.computeIfAbsent(t.parentId(), k -> new ArrayList<>()).add(t);
        for (WorkItem i : items) progress.computeIfAbsent(i.taskId(), k -> new ArrayList<>()).add(workflows.get(i.type()).progressOf(i));
        Map<Long, Figures> out = new HashMap<>();
        for (TaskRow t : tasks) if (t.parentId() == null) visit(t, children, progress, today, out);
        return out;
    }

    private static Figures visit(TaskRow t, Map<Long, List<TaskRow>> children, Map<Long, List<Integer>> progress,
                                 LocalDate today, Map<Long, Figures> out) {
        List<TaskRow> kids = children.getOrDefault(t.id(), List.of());
        Figures f;
        if (kids.isEmpty()) {
            Schedule s = new Schedule(t.start(), t.end());
            double planned = s.plannedPercent(today);
            double actual = Rollup.task(progress.getOrDefault(t.id(), List.of()));
            f = new Figures(planned, actual, s.lagDays(planned, actual), t.start(), t.end());
        } else {
            List<Rollup.Weighted> p = new ArrayList<>(), a = new ArrayList<>();
            LocalDate start = null, end = null;
            for (TaskRow k : kids) {
                Figures kf = visit(k, children, progress, today, out);
                double w = k.weight() == null ? 0 : k.weight();
                p.add(new Rollup.Weighted(w, kf.planned()));
                a.add(new Rollup.Weighted(w, kf.actual()));
                start = start == null || kf.start().isBefore(start) ? kf.start() : start;
                end = end == null || kf.end().isAfter(end) ? kf.end() : end;
            }
            double planned = Rollup.parent(p), actual = Rollup.parent(a);
            f = new Figures(planned, actual, new Schedule(start, end).lagDays(planned, actual), start, end);
        }
        out.put(t.id(), f);
        return f;
    }

    static long rootId(List<TaskRow> tasks) {
        return tasks.stream().filter(t -> t.parentId() == null).findFirst().orElseThrow().id();
    }
}
