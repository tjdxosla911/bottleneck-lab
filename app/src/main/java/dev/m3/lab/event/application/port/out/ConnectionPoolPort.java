package dev.m3.lab.event.application.port.out;

import dev.m3.lab.event.application.port.in.PoolStatusQuery.PoolStatus;

public interface ConnectionPoolPort {
    PoolStatus status();
}
