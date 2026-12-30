package dev.m3.lab.visit.application.port.in;

public interface CountTrafficUseCase {

    /** One request from the internet, counted in the current minute. In memory only: costs no I/O. */
    void count(boolean page, int status, long millis);

    /** Writes the finished minutes to the store (called every minute). */
    void flush();
}
