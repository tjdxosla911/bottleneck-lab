package dev.m3.lab.excel;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/**
 * Caps how many heavy exports run at once, so a 9 AM burst queues up
 * instead of starving every other screen of CPU, DB connections and heap.
 */
@Component
public class ExportGate {

    private final Semaphore permits;
    private final long waitSeconds;

    public ExportGate(@Value("${lab.excel.max-concurrent:4}") int maxConcurrent,
                      @Value("${lab.excel.wait-seconds:60}") long waitSeconds) {
        this.permits = new Semaphore(maxConcurrent, true);
        this.waitSeconds = waitSeconds;
    }

    public boolean tryEnter() throws InterruptedException {
        return permits.tryAcquire(waitSeconds, TimeUnit.SECONDS);
    }

    public void leave() {
        permits.release();
    }

    public int waiting() {
        return permits.getQueueLength();
    }
}
