package dev.m3.lab.pms.application.port.out;

import dev.m3.lab.pms.domain.Member;
import dev.m3.lab.pms.domain.WorkItem;
import dev.m3.lab.pms.domain.Workflow;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface PmsReadPort {

    record TaskRow(long id, Long parentId, String wbsCode, String sortKey, String name, Double weight,
                   LocalDate start, LocalDate end) {

        public int depth() {
            return wbsCode.split("\\.").length - 1;
        }
    }

    record HistoryEntry(long itemId, String memberId, String from, String to, String kind, String label, LocalDateTime at) { }

    List<Member> members();

    Map<String, Workflow> workflows();

    /** In WBS order (sort key). */
    List<TaskRow> tasks();

    List<WorkItem> items();

    Optional<WorkItem> item(long id);

    List<HistoryEntry> recentHistory(int limit);
}
