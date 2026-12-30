package dev.m3.lab.dealer.application.port.out;

import dev.m3.lab.dealer.domain.DealerHome;
import dev.m3.lab.dealer.domain.JobLine;

import java.util.List;
import java.util.Optional;

public interface DealerDashboardPort {

    Optional<DealerHome> home(String sql, int dealerId);

    List<JobLine> jobs(int dealerId);
}
