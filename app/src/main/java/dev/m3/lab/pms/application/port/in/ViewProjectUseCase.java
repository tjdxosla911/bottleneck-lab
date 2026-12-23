package dev.m3.lab.pms.application.port.in;

import dev.m3.lab.pms.domain.Member;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface ViewProjectUseCase {

    Dashboard view(String memberId);

    record Dashboard(Member me, List<Member> members, LocalDate today, Kpi kpi, List<Row> rows,
                     List<History> history, List<WorkflowView> workflows) { }

    record Kpi(double planned, double actual, Double spi, int delayedTasks, int items, int rejectedItems) { }

    /** node / parentNode: "t11", "i101" ids for the collapsible tree. items: the task's trace tree, depth-first. */
    record Row(long id, String node, String parentNode, int depth, String wbsCode, String name, LocalDate start,
               LocalDate end, double planned, double actual, int lagDays, boolean leaf, boolean hasChildren,
               List<ItemView> items) { }

    record ItemView(long id, String node, String parentNode, int depth, boolean hasChildren, String type, String typeName,
                    String title, String assigneeName, boolean mine, boolean rejected, int progress,
                    List<StepView> steps, List<Action> actions) { }

    record StepView(String name, int progress, String state) { }     // done | current | todo

    record Action(String transitionId, String label, String kind, boolean allowed, String reason) { }

    record History(LocalDateTime at, String memberName, String itemTitle, String from, String to, String kind, String label) { }

    record WorkflowView(String name, List<StepView> steps, List<TransitionView> transitions) { }

    record TransitionView(String from, String to, String kind, String role, boolean ownerOnly, String label) { }
}
