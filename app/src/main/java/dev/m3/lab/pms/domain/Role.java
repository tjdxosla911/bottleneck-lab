package dev.m3.lab.pms.domain;

public enum Role {
    ASSIGNEE("담당자"), REVIEWER("검토자"), PM("PM");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
