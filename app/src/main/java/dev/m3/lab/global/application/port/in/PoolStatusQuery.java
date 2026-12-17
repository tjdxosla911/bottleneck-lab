package dev.m3.lab.global.application.port.in;

/** DB connection pool pressure, read without touching the DB. Shared by every lab. */
public interface PoolStatusQuery {

    PoolStatus poolStatus();

    record PoolStatus(int active, int idle, int waiting, int max) {
    }
}
