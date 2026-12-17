package dev.m3.lab.excel.adapter.out.persistence;

import dev.m3.lab.excel.domain.TaskStatus;
import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "task")
class TaskJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id")
    private ProjectJpaEntity project;

    private String wbsCode;
    private String name;
    private String assignee;

    @Enumerated(EnumType.STRING)
    private TaskStatus status;

    private LocalDate plannedStart;
    private LocalDate plannedEnd;
    private Integer progress;
    private LocalDateTime updatedAt;

    protected TaskJpaEntity() {
    }

    Long getId() { return id; }
    ProjectJpaEntity getProject() { return project; }
    String getWbsCode() { return wbsCode; }
    String getName() { return name; }
    String getAssignee() { return assignee; }
    TaskStatus getStatus() { return status; }
    LocalDate getPlannedStart() { return plannedStart; }
    LocalDate getPlannedEnd() { return plannedEnd; }
    Integer getProgress() { return progress; }
}
