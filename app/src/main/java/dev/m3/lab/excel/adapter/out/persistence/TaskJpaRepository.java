package dev.m3.lab.excel.adapter.out.persistence;

import dev.m3.lab.excel.domain.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface TaskJpaRepository extends JpaRepository<TaskJpaEntity, Long> {

    /** Derived query: every matching entity at once, project loaded lazily per row. */
    List<TaskJpaEntity> findByProjectDepartmentAndStatus(String department, TaskStatus status);

    long countByProjectIdAndStatus(Long projectId, TaskStatus status);
}
