package dev.m3.lab.visit.application.port.in;

public interface PurgeExpiredVisitsUseCase {

    /** Deletes page views older than the retention period; returns how many. */
    long purgeExpired();
}
