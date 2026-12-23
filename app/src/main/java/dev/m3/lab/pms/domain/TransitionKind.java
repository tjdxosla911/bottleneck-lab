package dev.m3.lab.pms.domain;

/**
 * FORWARD moves on. REJECT either goes back to a configured step or, with no target, keeps the step and marks
 * the item rejected. RESUBMIT is how the assignee clears that mark.
 */
public enum TransitionKind { FORWARD, REJECT, RESUBMIT }
