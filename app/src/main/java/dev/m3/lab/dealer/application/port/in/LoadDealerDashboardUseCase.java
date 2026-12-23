package dev.m3.lab.dealer.application.port.in;

import dev.m3.lab.dealer.domain.DashboardVariant;
import dev.m3.lab.dealer.domain.DealerRow;

import java.util.List;

public interface LoadDealerDashboardUseCase {

    /** trusted: the benchmark runner, which may bypass the public demo's concurrency gates. */
    Dashboard load(DashboardVariant variant, boolean trusted);

    record Dashboard(DashboardVariant variant, double elapsedMs, List<DealerRow> rows) { }
}
