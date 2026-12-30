package dev.m3.lab.dealer.application.port.in;

import dev.m3.lab.dealer.domain.DashboardVariant;
import dev.m3.lab.dealer.domain.DealerHome;
import dev.m3.lab.dealer.domain.JobLine;

import java.util.List;

public interface LoadDealerDashboardUseCase {

    /** One owner's home screen. trusted: the benchmark runner, which may bypass the public demo's concurrency gates. */
    Dashboard load(DashboardVariant variant, int dealerId, boolean trusted);

    /** elapsedMs: the figures query alone, the part that differs between the variants. */
    record Dashboard(DashboardVariant variant, double elapsedMs, DealerHome home, List<JobLine> jobs) { }
}
