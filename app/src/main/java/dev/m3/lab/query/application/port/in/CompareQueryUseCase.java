package dev.m3.lab.query.application.port.in;

import dev.m3.lab.query.domain.Comparison;
import dev.m3.lab.query.domain.QueryCase;

import java.util.List;

public interface CompareQueryUseCase {

    List<QueryCase> cases();

    /** Runs BEFORE and AFTER several times each and returns the median runs. */
    Comparison compare(String caseId);
}
