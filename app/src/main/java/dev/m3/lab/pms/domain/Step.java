package dev.m3.lab.pms.domain;

/** A workflow step. Its progress is what a work item in this step counts for. */
public record Step(String code, String name, int progress, int seq) { }
