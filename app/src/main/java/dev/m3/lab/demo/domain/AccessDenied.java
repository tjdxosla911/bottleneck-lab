package dev.m3.lab.demo.domain;

/** The presented token cannot start a live run; the message says why, for the visitor. */
public class AccessDenied extends RuntimeException {

    public AccessDenied(String message) {
        super(message);
    }
}
