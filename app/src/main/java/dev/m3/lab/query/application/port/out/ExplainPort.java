package dev.m3.lab.query.application.port.out;

import dev.m3.lab.query.domain.PlanSummary;
import dev.m3.lab.query.domain.Probe;

/** Executes a probe for real and reports the plan the database used. Never changes data. */
public interface ExplainPort {
    PlanSummary explain(Probe probe);
}
