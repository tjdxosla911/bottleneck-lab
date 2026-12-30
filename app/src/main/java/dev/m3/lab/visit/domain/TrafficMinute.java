package dev.m3.lab.visit.domain;

import java.time.Instant;

/** One minute of requests from the internet: how many, how many were pages, 5xx errors, response times. */
public record TrafficMinute(Instant minute, int requests, int pages, int errors, int p95Ms, int maxMs) { }
