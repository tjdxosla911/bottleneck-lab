package dev.m3.lab.progress.adapter.out.persistence;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "wbs_project")
class WbsProjectJpaEntity {

    @Id
    private Long id;
    private String name;
    private Integer policyVersion;

    protected WbsProjectJpaEntity() {
    }

    String getName() { return name; }
    Integer getPolicyVersion() { return policyVersion; }
}
