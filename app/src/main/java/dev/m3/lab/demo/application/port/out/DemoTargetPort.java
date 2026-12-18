package dev.m3.lab.demo.application.port.out;

import dev.m3.lab.global.variant.Variant;

import java.util.Optional;

/** The isolated demo server, seen from the load generator. Every call is a real HTTP request. */
public interface DemoTargetPort {

    enum OrderOutcome { ORDERED, SOLD_OUT, ERROR }

    record Gauges(Long heapMb, Integer dbWaiting, long uptimeMs) {
    }

    void resetEvent(int stock);

    OrderOutcome order(Variant variant, String userId);

    /** Downloads the whole export and throws the bytes away. */
    boolean download(Variant variant);

    /** One request to the "other screen" of the scenario. */
    boolean screen(String path);

    /** Heap and DB pool readings, or empty when the server does not answer. */
    Optional<Gauges> gauges();
}
