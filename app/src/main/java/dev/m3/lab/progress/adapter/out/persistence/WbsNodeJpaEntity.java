package dev.m3.lab.progress.adapter.out.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "wbs_node")
class WbsNodeJpaEntity {

    @Id
    private Long id;
    private Long projectId;
    private Long parentId;
    private String wbsCode;
    private String sortKey;
    private String name;
    private String statusName;
    private Integer progress;
    private BigDecimal plannedHours;
    private BigDecimal manualWeight;

    protected WbsNodeJpaEntity() {
    }

    Long getId() { return id; }
    Long getProjectId() { return projectId; }
    Long getParentId() { return parentId; }
    String getWbsCode() { return wbsCode; }
    String getSortKey() { return sortKey; }
    String getName() { return name; }
    String getStatusName() { return statusName; }
    Integer getProgress() { return progress; }
    BigDecimal getPlannedHours() { return plannedHours; }
    BigDecimal getManualWeight() { return manualWeight; }

    void changeProgress(int progress) {
        this.progress = progress;
    }
}
