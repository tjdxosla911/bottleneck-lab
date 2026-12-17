package dev.m3.lab.event.application.port.out;

/** External payment gateway approval. Slow and outside our control. */
public interface PaymentPort {
    void approve(String userId, int amount);
}
