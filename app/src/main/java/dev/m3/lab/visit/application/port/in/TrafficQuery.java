package dev.m3.lab.visit.application.port.in;

import dev.m3.lab.visit.domain.TrafficSeries;

public interface TrafficQuery {

    /** hours: 1, 6, 24 or 168. */
    TrafficSeries series(int hours);
}
