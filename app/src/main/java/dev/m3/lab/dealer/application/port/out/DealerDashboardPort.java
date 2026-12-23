package dev.m3.lab.dealer.application.port.out;

import dev.m3.lab.dealer.domain.DealerRow;

import java.util.List;

public interface DealerDashboardPort {

    List<DealerRow> query(String sql);
}
