package dev.m3.lab.visit.adapter.in.schedule;

import dev.m3.lab.visit.application.port.in.CountTrafficUseCase;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Writes each finished minute of request counts a few seconds after the minute ends. */
@Component
class TrafficFlushScheduler {

    private final CountTrafficUseCase traffic;

    TrafficFlushScheduler(CountTrafficUseCase traffic) {
        this.traffic = traffic;
    }

    @Scheduled(cron = "5 * * * * *")
    void flush() {
        traffic.flush();
    }
}
