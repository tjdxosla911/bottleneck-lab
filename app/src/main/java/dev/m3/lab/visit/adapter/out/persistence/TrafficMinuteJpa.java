package dev.m3.lab.visit.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "traffic_minute")
class TrafficMinuteJpa {

    @Id
    Instant minute;

    @Column(nullable = false)
    int requests;

    @Column(nullable = false)
    int pages;

    @Column(nullable = false)
    int errors;

    @Column(name = "p95_ms", nullable = false)
    int p95Ms;

    @Column(name = "max_ms", nullable = false)
    int maxMs;

    protected TrafficMinuteJpa() { }

    TrafficMinuteJpa(Instant minute, int requests, int pages, int errors, int p95Ms, int maxMs) {
        this.minute = minute;
        this.requests = requests;
        this.pages = pages;
        this.errors = errors;
        this.p95Ms = p95Ms;
        this.maxMs = maxMs;
    }
}
