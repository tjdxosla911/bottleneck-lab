package dev.m3.lab.visit.domain;

import java.time.Instant;
import java.util.List;

/**
 * Requests per minute over a range, in buckets of bucketMinutes (1 for the last hour, coarser for longer ranges).
 * rpm and pageRpm are averages over the bucket; p95Ms and maxMs are the worst minute in it.
 */
public record TrafficSeries(int hours, int bucketMinutes, List<Point> points, long requests, long errors,
                            double peakRpm, Instant peakAt) {

    /** Columns for the chart script (plain numbers serialize everywhere). */
    public List<Long> times() { return points.stream().map(p -> p.start().toEpochMilli()).toList(); }
    public List<Double> rpms() { return points.stream().map(p -> Math.round(p.rpm() * 100) / 100.0).toList(); }
    public List<Double> pageRpms() { return points.stream().map(p -> Math.round(p.pageRpm() * 100) / 100.0).toList(); }
    public List<Long> errorCounts() { return points.stream().map(Point::errors).toList(); }
    public List<Integer> p95s() { return points.stream().map(Point::p95Ms).toList(); }

    public double currentRpm() { return points.isEmpty() ? 0 : points.getLast().rpm(); }

    public record Point(Instant start, double rpm, double pageRpm, long errors, int p95Ms, int maxMs) { }
}
