package dev.m3.lab.excel.adapter.out.persistence;

import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import dev.m3.lab.excel.application.port.out.StreamTaskRowsPort;
import dev.m3.lab.excel.domain.ExportCondition;
import dev.m3.lab.excel.domain.TaskRow;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.Consumer;
import java.util.stream.Stream;

import static dev.m3.lab.excel.adapter.out.persistence.QProjectJpaEntity.projectJpaEntity;
import static dev.m3.lab.excel.adapter.out.persistence.QTaskJpaEntity.taskJpaEntity;

/**
 * AFTER-side reads: QueryDSL dynamic conditions + DTO projection, streamed with a JDBC fetch size.
 * No entities, no persistence context; only FETCH_SIZE rows are in memory at a time.
 * PostgreSQL streams only with autocommit off, hence the read-only transaction around the cursor.
 */
@Component
class QuerydslTaskStreamAdapter implements StreamTaskRowsPort {

    static final int FETCH_SIZE = 1_000;

    private final JPAQueryFactory queryFactory;

    QuerydslTaskStreamAdapter(JPAQueryFactory queryFactory) {
        this.queryFactory = queryFactory;
    }

    @Override
    @Transactional(readOnly = true)
    public void forEach(ExportCondition c, Consumer<TaskRow> consumer) {
        var task = taskJpaEntity;
        var project = projectJpaEntity;
        try (Stream<TaskRow> rows = queryFactory
                .select(Projections.constructor(TaskRow.class,
                        task.id, project.department, project.name, task.wbsCode, task.name,
                        task.assignee, task.status, task.plannedStart, task.plannedEnd, task.progress))
                .from(task)
                .join(task.project, project)
                .where(where(c))
                .orderBy(task.id.asc())
                .setHint("org.hibernate.fetchSize", FETCH_SIZE)
                .setHint("org.hibernate.readOnly", true)
                .stream()) {
            rows.forEach(consumer);
        }
    }

    private static BooleanBuilder where(ExportCondition c) {
        var task = taskJpaEntity;
        var project = projectJpaEntity;
        BooleanBuilder b = new BooleanBuilder();
        if (c.department() != null) b.and(project.department.eq(c.department()));
        if (c.status() != null) b.and(task.status.eq(c.status()));
        if (c.assignee() != null) b.and(task.assignee.eq(c.assignee()));
        if (c.endFrom() != null) b.and(task.plannedEnd.goe(c.endFrom()));
        if (c.endTo() != null) b.and(task.plannedEnd.loe(c.endTo()));
        return b;
    }
}
