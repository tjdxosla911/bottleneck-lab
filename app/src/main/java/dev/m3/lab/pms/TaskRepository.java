package dev.m3.lab.pms;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TaskRepository extends JpaRepository<Task, Long> {

    /** Derived query used by the legacy (BEFORE) export: loads every matching entity at once. */
    List<Task> findByProjectDepartmentAndStatus(String department, TaskStatus status);

    /** Light query used as the "other screen" probe while exports run. */
    long countByProjectIdAndStatus(Long projectId, TaskStatus status);
}
