package dev.m3.lab.event.application.port.in;

/** DB connection pool pressure, read without touching the DB. */
public interface PoolStatusQuery {

    PoolStatus poolStatus();

    record PoolStatus(int active, int waiting) {
    }
}
