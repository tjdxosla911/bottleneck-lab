package dev.m3.lab.bench;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** One k6 run, as written by handleSummary() in bench/*.js. Missing numbers stay null. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BenchRun(
        String lab,
        String variant,
        int users,
        String at,
        Integer downloadOk,
        Integer downloadFail,
        Integer downloadUnfinished,
        Long downloadP95Ms,
        Long downloadMaxMs,
        Long probeP50Ms,
        Long probeP95Ms,
        Long probeMaxMs,
        Integer probeFail,
        Long heapPeakMb) {
}
