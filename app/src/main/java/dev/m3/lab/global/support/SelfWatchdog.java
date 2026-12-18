package dev.m3.lab.global.support;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Restarts this server when it stops answering. Docker only restarts a container whose process exits;
 * a JVM stuck in GC or out of threads keeps running and answers nobody. So the app probes its own
 * liveness endpoint (no DB involved) and, after {@code lab.watchdog.unresponsive-seconds} without an
 * answer, halts. The container's restart policy brings it back in seconds. No Docker socket needed.
 */
@Component
public class SelfWatchdog {

    private static final Logger log = LoggerFactory.getLogger(SelfWatchdog.class);

    private final boolean enabled;
    private final long limitMs;
    private final URI liveness;

    public SelfWatchdog(@Value("${lab.watchdog.enabled:true}") boolean enabled,
                        @Value("${lab.watchdog.unresponsive-seconds:60}") long seconds,
                        @Value("${server.port:8080}") int port) {
        this.enabled = enabled;
        this.limitMs = seconds * 1000;
        this.liveness = URI.create("http://127.0.0.1:" + port + "/actuator/health/liveness");
    }

    @EventListener(ApplicationReadyEvent.class)
    public void start() {
        if (!enabled) return;
        // a platform daemon thread, so it does not wait in line behind thousands of virtual threads
        Thread t = new Thread(this::watch, "self-watchdog");
        t.setDaemon(true);
        t.start();
        log.info("self-watchdog on: halts after {} s without an answer", limitMs / 1000);
    }

    private void watch() {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        HttpRequest probe = HttpRequest.newBuilder(liveness).timeout(Duration.ofSeconds(3)).GET().build();
        long lastAnswer = System.nanoTime();
        while (true) {
            try {
                Thread.sleep(2_000);
                if (http.send(probe, HttpResponse.BodyHandlers.discarding()).statusCode() == 200) {
                    lastAnswer = System.nanoTime();
                }
            } catch (InterruptedException e) {
                return;
            } catch (Exception ignored) {
                // no answer: counts against the limit
            }
            long silentMs = (System.nanoTime() - lastAnswer) / 1_000_000;
            if (silentMs > limitMs) {
                log.error("no answer for {} s: overloaded, halting so the container restarts clean", silentMs / 1000);
                Runtime.getRuntime().halt(3);
            }
        }
    }
}
