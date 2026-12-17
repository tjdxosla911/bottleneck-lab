package dev.m3.lab.event.domain;

public class SoldOutException extends RuntimeException {
    public SoldOutException() {
        super("sold out", null, false, false);
    }
}
