package dev.m3.lab.dealer.application.service;

import dev.m3.lab.dealer.application.port.in.LoadDealerDashboardUseCase;
import dev.m3.lab.dealer.application.port.out.DealerDashboardPort;
import dev.m3.lab.dealer.domain.DashboardBusy;
import dev.m3.lab.dealer.domain.DashboardVariant;
import dev.m3.lab.dealer.domain.DealerHome;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.Semaphore;

/**
 * Times the query on the server, so the page shows database work, not network.
 * Visitors share the database with every other lab: one BEFORE at a time, a few AFTERs.
 */
@Service
public class DealerDashboardService implements LoadDealerDashboardUseCase {

    private final DealerDashboardPort port;
    private final Map<DashboardVariant, Semaphore> gates = Map.of(
            DashboardVariant.BEFORE, new Semaphore(1),
            DashboardVariant.AFTER, new Semaphore(4));

    public DealerDashboardService(DealerDashboardPort port) {
        this.port = port;
    }

    @Override
    public Dashboard load(DashboardVariant variant, int dealerId, boolean trusted) {
        if (trusted) {
            return timed(variant, dealerId);
        }
        Semaphore gate = gates.get(variant);
        if (!gate.tryAcquire()) {
            throw new DashboardBusy("다른 방문자가 실행 중입니다. 잠시 후 다시 눌러 주세요");
        }
        try {
            return timed(variant, dealerId);
        } finally {
            gate.release();
        }
    }

    private Dashboard timed(DashboardVariant variant, int dealerId) {
        long t0 = System.nanoTime();
        DealerHome home = port.home(variant.sql(), dealerId)
                .orElseThrow(() -> new IllegalArgumentException("no dealer " + dealerId));
        double ms = (System.nanoTime() - t0) / 1e6;
        return new Dashboard(variant, ms, home, port.jobs(dealerId));
    }
}
