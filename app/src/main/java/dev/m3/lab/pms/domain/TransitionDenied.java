package dev.m3.lab.pms.domain;

public class TransitionDenied extends RuntimeException {

    public TransitionDenied(String reason) {
        super(reason);
    }
}
