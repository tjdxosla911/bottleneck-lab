package dev.m3.lab.excel;

import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Projections;
import com.querydsl.jpa.impl.JPAQueryFactory;
import org.springframework.stereotype.Repository;

import java.util.stream.Stream;

import static dev.m3.lab.pms.QProject.project;
import static dev.m3.lab.pms.QTask.task;

@Repository
public class TaskExportQuery {

    static final int FETCH_SIZE = 1_000;

    private final JPAQueryFactory queryFactory;

    public TaskExportQuery(JPAQueryFactory queryFactory) {
        this.queryFactory = queryFactory;
    }

    /**
     * Streams rows with a JDBC fetch size, so only FETCH_SIZE rows sit in memory at a time.
     * Must be consumed inside a read-only transaction (PostgreSQL streams only with autocommit off).
     */
    public Stream<TaskRow> stream(ExportCondition c) {
        return queryFactory
                .select(Projections.constructor(TaskRow.class,
                        task.id, project.department, project.name, task.wbsCode, task.name,
                        task.assignee, task.status, task.plannedStart, task.plannedEnd, task.progress))
                .from(task)
                .join(task.project, project)
                .where(where(c))
                .orderBy(task.id.asc())
                .setHint("org.hibernate.fetchSize", FETCH_SIZE)
                .setHint("org.hibernate.readOnly", true)
                .stream();
    }

    private BooleanBuilder where(ExportCondition c) {
        BooleanBuilder b = new BooleanBuilder();
        if (c.department() != null) b.and(project.department.eq(c.department()));
        if (c.status() != null) b.and(task.status.eq(c.status()));
        if (c.assignee() != null) b.and(task.assignee.eq(c.assignee()));
        if (c.endFrom() != null) b.and(task.plannedEnd.goe(c.endFrom()));
        if (c.endTo() != null) b.and(task.plannedEnd.loe(c.endTo()));
        return b;
    }
}
