package dev.m3.lab.visit.application.service;

import dev.m3.lab.visit.application.port.in.PurgeExpiredVisitsUseCase;
import dev.m3.lab.visit.application.port.in.RecordVisitUseCase;
import dev.m3.lab.visit.application.port.in.VisitReportQuery;
import dev.m3.lab.visit.application.port.out.TrafficStorePort;
import dev.m3.lab.visit.application.port.out.VisitStorePort;
import dev.m3.lab.visit.application.port.out.VisitStorePort.Dimension;
import dev.m3.lab.visit.domain.Visit;
import dev.m3.lab.visit.domain.VisitReport;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Service
public class VisitService implements RecordVisitUseCase, VisitReportQuery, PurgeExpiredVisitsUseCase {

    public static final Duration RETENTION = Duration.ofDays(90);

    private static final Set<Integer> PERIODS = Set.of(1, 7, 30, 90);

    private static final Logger log = LoggerFactory.getLogger(VisitService.class);

    private final VisitStorePort store;
    private final TrafficStorePort traffic;

    /** One writer and a bounded queue: under a flood the extra page views are dropped, never the pages. */
    private final ThreadPoolExecutor writer = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(1000), Thread.ofVirtual().name("visit-writer").factory(),
            new ThreadPoolExecutor.DiscardPolicy());

    public VisitService(VisitStorePort store, TrafficStorePort traffic) {
        this.store = store;
        this.traffic = traffic;
    }

    @Override
    public void record(Visit visit) {
        writer.execute(() -> {
            try {
                store.save(visit);
            } catch (RuntimeException e) {
                log.warn("visit not saved: {}", e.toString());
            }
        });
    }

    @Override
    public VisitReport report(int days, boolean bots) {
        int d = PERIODS.contains(days) ? days : 7;
        LocalDate from = LocalDate.now(Visit.KST).minusDays(d - 1L);
        return new VisitReport(d, bots, store.pageViews(from, bots), store.visitors(from, bots),
                store.pathHits(from, bots, "/files/"), store.tries(from, bots), store.testers(from, bots),
                store.daily(from, bots), store.top(Dimension.PATH, from, bots, 15),
                store.top(Dimension.COUNTRY, from, bots, 15), store.top(Dimension.REFERRER_HOST, from, bots, 15),
                store.tryKinds(from, bots), store.testerList(from, bots, 50), store.recentTries(from, bots, 100),
                store.recent(from, bots, 200));
    }

    @Override
    public long purgeExpired() {
        Instant before = Instant.now().minus(RETENTION);
        traffic.deleteBefore(before);
        return store.deleteBefore(before);
    }
}
