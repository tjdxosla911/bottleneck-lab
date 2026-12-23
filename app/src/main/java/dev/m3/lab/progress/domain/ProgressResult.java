package dev.m3.lab.progress.domain;

/**
 * Either a number with the weight it carries upward, or the reason it cannot be a number.
 * An empty input becomes a visible reason here, never a silent 0% or a NullPointerException.
 */
public sealed interface ProgressResult {

    /** Leaves below (or this leaf itself) that could not be measured. */
    int unmeasured();

    default boolean isMeasured() {
        return this instanceof Measured;
    }

    record Measured(double percent, double weight, int unmeasured) implements ProgressResult {
    }

    record NotMeasured(String reason, int unmeasured) implements ProgressResult {
    }
}
