package dev.m3.lab.pms.domain;

/** {@code to} null means the item stays in {@code from}. */
public record Transition(String id, String from, String to, TransitionKind kind, Role role, boolean ownerOnly, String label) {

    public boolean stays() {
        return to == null;
    }
}
