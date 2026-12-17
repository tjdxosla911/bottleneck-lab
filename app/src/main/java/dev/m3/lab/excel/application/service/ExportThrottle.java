package dev.m3.lab.excel.application.service;

import dev.m3.lab.excel.application.port.in.ExportQueueQuery;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Admission control for heavy exports: at most {@code maxConcurrent} run, the rest wait in a fair queue
 * up to {@code waitSeconds} and are then told to retry. Plain Java; the policy is an application concern.
 */
@Component
public class ExportThrottle implements ExportQueueQuery {

    private final Semaphore permits;
    private final long waitSeconds;

    public ExportThrottle(@Value("${lab.excel.max-concurrent:4}") int maxConcurrent,
                          @Value("${lab.excel.wait-seconds:60}") long waitSeconds) {
        this.permits = new Semaphore(maxConcurrent, true);
        this.waitSeconds = waitSeconds;
    }

    boolean tryEnter() throws InterruptedException {
        return permits.tryAcquire(waitSeconds, TimeUnit.SECONDS);
    }

    void leave() {
        permits.release();
    }

    @Override
    public int waitingExports() {
        return permits.getQueueLength();
    }
}
