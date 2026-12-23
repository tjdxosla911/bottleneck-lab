package dev.m3.lab.progress.domain;

/** A published, read-only rule set. Every result records the version that produced it. */
public record ProgressPolicy(int version, Weighting weighting, boolean doneIsFull, String note) {
}
