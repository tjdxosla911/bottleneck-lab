package dev.m3.lab.progress.domain;

/** How much each child counts toward its parent. */
public enum Weighting {
    /** every child counts the same */
    EQUAL,
    /** children count by planned hours */
    PLANNED_HOURS
}
