package dev.m3.lab.excel.adapter.out.persistence;

import dev.m3.lab.excel.application.port.out.CountTasksPort;
import dev.m3.lab.excel.application.port.out.LoadTaskRowsPort;
import dev.m3.lab.excel.domain.ExportCondition;
import dev.m3.lab.excel.domain.TaskRow;
import dev.m3.lab.excel.domain.TaskStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * BEFORE-side reads: a derived query method returning managed entities.
 * All rows and entities live in the persistence context at once; the lazy project adds N+1 queries.
 */
@Component
class EntityListTaskAdapter implements LoadTaskRowsPort, CountTasksPort {

    private final TaskJpaRepository tasks;

    EntityListTaskAdapter(TaskJpaRepository tasks) {
        this.tasks = tasks;
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaskRow> loadAll(ExportCondition c) {
        return tasks.findByProjectDepartmentAndStatus(c.department(), c.status()).stream()
                .map(t -> new TaskRow(t.getId(), t.getProject().getDepartment(), t.getProject().getName(),
                        t.getWbsCode(), t.getName(), t.getAssignee(), t.getStatus(),
                        t.getPlannedStart(), t.getPlannedEnd(), t.getProgress()))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long count(long projectId, TaskStatus status) {
        return tasks.countByProjectIdAndStatus(projectId, status);
    }
}
