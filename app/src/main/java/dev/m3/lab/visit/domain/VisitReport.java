package dev.m3.lab.visit.domain;

import java.time.Instant;
import java.util.List;

/** The admin page for one period: totals, top lists and the latest page views. */
public record VisitReport(int days, boolean bots, long pageViews, long visitors, long resumeDownloads,
                          long tries, long testers, List<Count> daily, List<Count> pages, List<Count> countries,
                          List<Count> referrers, List<Count> tryKinds, List<Tester> testerList, List<Visit> recentTries,
                          List<Visit> recent) {

    /** The busiest day's count, to scale the daily bars (at least 1). */
    public long maxDaily() {
        return daily.stream().mapToLong(Count::n).max().orElse(1);
    }

    public record Count(String key, long n) { }

    /** One address that tried a demo in the period: how much it tried, how much it read, when. */
    public record Tester(String ip, String country, String city, long tries, long pages, Instant first, Instant last) { }
}
