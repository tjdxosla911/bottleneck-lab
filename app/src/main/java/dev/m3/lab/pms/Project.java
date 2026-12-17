package dev.m3.lab.pms;

import jakarta.persistence.*;

@Entity
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String department;

    protected Project() {
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDepartment() { return department; }
}
