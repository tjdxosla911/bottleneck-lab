package dev.m3.lab.pms.application.port.in;

public interface ResetDemoUseCase {

    /** Rebuilds the demo project with dates relative to today, so the schedule always looks current. */
    void reset();
}
