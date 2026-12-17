package dev.m3.lab.event;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Stands in for an external PG approval call: fixed latency, no real money. */
@Component
public class FakePaymentGateway {

    private final long latencyMs;

    public FakePaymentGateway(@Value("${lab.event.payment-latency-ms:200}") long latencyMs) {
        this.latencyMs = latencyMs;
    }

    public void approve(String userId, int amount) {
        try {
            Thread.sleep(latencyMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("payment interrupted", e);
        }
    }
}
