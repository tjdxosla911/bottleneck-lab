package dev.m3.lab.query.domain;

/** A slow query from the field, why it is slow, and the rewritten one. */
public record QueryCase(
        String id,
        String title,
        String symptom,
        String cause,
        String fix,
        Probe before,
        Probe after) {
}
