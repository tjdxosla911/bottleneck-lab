package dev.m3.lab.event.domain;

public class DuplicateOrderException extends RuntimeException {
    public DuplicateOrderException() {
        super("already ordered", null, false, false);
    }
}
