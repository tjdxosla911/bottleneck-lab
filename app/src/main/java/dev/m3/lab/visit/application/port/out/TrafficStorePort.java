package dev.m3.lab.visit.application.port.out;

import dev.m3.lab.visit.domain.TrafficMinute;

import java.time.Instant;
import java.util.List;

public interface TrafficStorePort {

    void save(TrafficMinute minute);

    /** Stored minutes with from <= minute < to, oldest first. */
    List<TrafficMinute> between(Instant from, Instant to);

    long deleteBefore(Instant before);
}
