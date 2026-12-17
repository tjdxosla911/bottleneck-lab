package dev.m3.lab.global.application.service;

import dev.m3.lab.global.application.port.in.PoolStatusQuery;
import dev.m3.lab.global.application.port.out.ConnectionPoolPort;
import org.springframework.stereotype.Service;

@Service
public class PoolStatusService implements PoolStatusQuery {

    private final ConnectionPoolPort pool;

    public PoolStatusService(ConnectionPoolPort pool) {
        this.pool = pool;
    }

    @Override
    public PoolStatus poolStatus() {
        return pool.status();
    }
}
