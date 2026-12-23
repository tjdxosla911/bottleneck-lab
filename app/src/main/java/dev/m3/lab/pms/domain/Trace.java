package dev.m3.lab.pms.domain;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Traceability chain under a WBS task: 요구사항 > 설계 > 개발 > 테스트 > 이행 > 산출물.
 * Each item hangs under the level right above it; a defect hangs under a test.
 */
public final class Trace {

    public static final List<String> ORDER = List.of("REQ", "DES", "DEV", "TST", "MIG", "DOC");

    private Trace() { }

    public static boolean allows(String parentType, String childType) {
        if (parentType == null) return childType.equals(ORDER.getFirst());
        if (childType.equals("DEF")) return parentType.equals("TST");
        int p = ORDER.indexOf(parentType), c = ORDER.indexOf(childType);
        return p >= 0 && c == p + 1;
    }

    /** Throws when an item sits under the wrong level or under another task's item. */
    public static void check(List<WorkItem> items) {
        Map<Long, WorkItem> byId = items.stream().collect(Collectors.toMap(WorkItem::id, Function.identity()));
        for (WorkItem i : items) {
            WorkItem parent = i.parentId() == null ? null : byId.get(i.parentId());
            if (i.parentId() != null && (parent == null || parent.taskId() != i.taskId())) {
                throw new IllegalArgumentException("item " + i.id() + ": parent must be in the same task");
            }
            if (!allows(parent == null ? null : parent.type(), i.type())) {
                throw new IllegalArgumentException("item " + i.id() + ": " + i.type() + " cannot sit under "
                        + (parent == null ? "the WBS task" : parent.type()));
            }
        }
    }
}
