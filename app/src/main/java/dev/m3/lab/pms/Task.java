package dev.m3.lab.pms;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id")
    private Project project;

    private String wbsCode;
    private String name;
    private String assignee;

    @Enumerated(EnumType.STRING)
    private TaskStatus status;

    private LocalDate plannedStart;
    private LocalDate plannedEnd;
    private Integer progress;
    private LocalDateTime updatedAt;

    protected Task() {
    }

    public Long getId() { return id; }
    public Project getProject() { return project; }
    public String getWbsCode() { return wbsCode; }
    public String getName() { return name; }
    public String getAssignee() { return assignee; }
    public TaskStatus getStatus() { return status; }
    public LocalDate getPlannedStart() { return plannedStart; }
    public LocalDate getPlannedEnd() { return plannedEnd; }
    public Integer getProgress() { return progress; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
