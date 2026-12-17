package dev.m3.lab.query.application.service;

import dev.m3.lab.query.application.port.in.CompareQueryUseCase;
import dev.m3.lab.query.application.port.out.ExplainPort;
import dev.m3.lab.query.domain.Comparison;
import dev.m3.lab.query.domain.PlanSummary;
import dev.m3.lab.query.domain.Probe;
import dev.m3.lab.query.domain.QueryCase;
import dev.m3.lab.query.domain.QueryCases;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Measurement policy: one warm-up run (so both sides start with the same cache), then N runs, median by time.
 * A single run would mostly measure cache luck.
 */
@Service
public class QueryComparisonService implements CompareQueryUseCase {

    private final ExplainPort explain;
    private final int runs;

    public QueryComparisonService(ExplainPort explain, @Value("${lab.query.runs:5}") int runs) {
        this.explain = explain;
        this.runs = runs;
    }

    @Override
    public List<QueryCase> cases() {
        return QueryCases.ALL;
    }

    @Override
    public Comparison compare(String caseId) {
        QueryCase c = QueryCases.find(caseId).orElseThrow(() -> new NoSuchElementException(caseId));
        return new Comparison(c, median(c.before()), median(c.after()));
    }

    private PlanSummary median(Probe probe) {
        explain.explain(probe);
        List<PlanSummary> results = new ArrayList<>();
        for (int i = 0; i < runs; i++) {
            results.add(explain.explain(probe));
        }
        results.sort(Comparator.comparingDouble(PlanSummary::executionMs));
        return results.get(results.size() / 2);
    }
}
