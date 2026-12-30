package dev.m3.lab.visit.domain;

import java.util.List;

/** The admin page for one period: totals, top lists and the latest page views. */
public record VisitReport(int days, boolean bots, long pageViews, long visitors, long resumeDownloads,
                          List<Count> daily, List<Count> pages, List<Count> countries, List<Count> referrers,
                          List<Visit> recent) {

    /** The busiest day's count, to scale the daily bars (at least 1). */
    public long maxDaily() {
        return daily.stream().mapToLong(Count::n).max().orElse(1);
    }

    public record Count(String key, long n) { }
}
