package dev.m3.lab.visit.adapter.in.schedule;

import dev.m3.lab.visit.application.port.in.PurgeExpiredVisitsUseCase;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Page views are kept 90 days, then deleted. */
@Component
class VisitRetentionScheduler {

    private static final Logger log = LoggerFactory.getLogger(VisitRetentionScheduler.class);

    private final PurgeExpiredVisitsUseCase visits;

    VisitRetentionScheduler(PurgeExpiredVisitsUseCase visits) {
        this.visits = visits;
    }

    @Scheduled(cron = "0 30 4 * * *", zone = "Asia/Seoul")
    void purge() {
        log.info("visit log: {} rows older than 90 days deleted", visits.purgeExpired());
    }
}
