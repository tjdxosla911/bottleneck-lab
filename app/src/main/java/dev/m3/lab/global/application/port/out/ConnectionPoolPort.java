package dev.m3.lab.global.application.port.out;

import dev.m3.lab.global.application.port.in.PoolStatusQuery.PoolStatus;

public interface ConnectionPoolPort {
    PoolStatus status();
}
