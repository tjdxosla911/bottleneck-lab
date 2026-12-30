package dev.m3.lab.visit.application.port.out;

import dev.m3.lab.visit.domain.Visit;
import dev.m3.lab.visit.domain.VisitReport.Count;
import dev.m3.lab.visit.domain.VisitReport.Tester;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public interface VisitStorePort {

    enum Dimension { PATH, COUNTRY, REFERRER_HOST }

    void save(Visit visit);

    long pageViews(LocalDate from, boolean bots);

    long tries(LocalDate from, boolean bots);

    long testers(LocalDate from, boolean bots);

    /** Tries grouped by what was tried, without the details ("Lab 5 · After"). */
    List<Count> tryKinds(LocalDate from, boolean bots);

    List<Tester> testerList(LocalDate from, boolean bots, int limit);

    List<Visit> recentTries(LocalDate from, boolean bots, int limit);

    long visitors(LocalDate from, boolean bots);

    long pathHits(LocalDate from, boolean bots, String pathPrefix);

    List<Count> daily(LocalDate from, boolean bots);

    List<Count> top(Dimension dimension, LocalDate from, boolean bots, int limit);

    List<Visit> recent(LocalDate from, boolean bots, int limit);

    long deleteBefore(Instant before);
}
