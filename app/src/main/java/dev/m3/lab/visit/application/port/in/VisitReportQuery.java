package dev.m3.lab.visit.application.port.in;

import dev.m3.lab.visit.domain.VisitReport;

public interface VisitReportQuery {

    /** days: 1 = today (KST), 7, 30 or 90, counting today. bots: include crawlers and scripts. */
    VisitReport report(int days, boolean bots);
}
