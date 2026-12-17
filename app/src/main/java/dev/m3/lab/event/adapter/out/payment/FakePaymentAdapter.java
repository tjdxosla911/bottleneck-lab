package dev.m3.lab.event.adapter.out.payment;

import dev.m3.lab.event.application.port.out.PaymentPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Stands in for a PG approval call: fixed latency, no real money. */
@Component
class FakePaymentAdapter implements PaymentPort {

    private final long latencyMs;

    FakePaymentAdapter(@Value("${lab.event.payment-latency-ms:200}") long latencyMs) {
        this.latencyMs = latencyMs;
    }

    @Override
    public void approve(String userId, int amount) {
        try {
            Thread.sleep(latencyMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("payment interrupted", e);
        }
    }
}
