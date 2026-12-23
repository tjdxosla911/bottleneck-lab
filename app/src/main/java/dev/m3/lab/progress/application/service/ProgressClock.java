package dev.m3.lab.progress.application.service;

import java.time.LocalDate;
import java.time.ZoneId;

/** Snapshots are per business day in Korea. */
final class ProgressClock {

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private ProgressClock() {
    }

    static LocalDate today() {
        return LocalDate.now(SEOUL);
    }
}
