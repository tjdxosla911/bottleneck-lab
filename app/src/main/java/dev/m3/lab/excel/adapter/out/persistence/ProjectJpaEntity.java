package dev.m3.lab.excel.adapter.out.persistence;

import jakarta.persistence.*;

@Entity
@Table(name = "project")
class ProjectJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String department;

    protected ProjectJpaEntity() {
    }

    Long getId() { return id; }
    String getName() { return name; }
    String getDepartment() { return department; }
}
