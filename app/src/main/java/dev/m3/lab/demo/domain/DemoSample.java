package dev.m3.lab.demo.domain;

/**
 * One reading of the demo server, taken every few hundred milliseconds.
 *
 * @param t         seconds since the run started
 * @param serverUp  false when the demo server did not answer (e.g. it died of OutOfMemoryError)
 * @param screenMs  how long the "other screen" makes people wait right now: the slower of the requests that
 *                  just finished and the oldest one still waiting (so a stall rises live instead of going silent)
 */
public record DemoSample(
        double t,
        boolean serverUp,
        Long heapMb,
        Integer dbWaiting,
        double screenMs,
        int screenFailTotal,
        int orderedTotal,
        int soldOutTotal,
        int errorTotal,
        int downloadOkTotal,
        int downloadFailTotal) {
}
