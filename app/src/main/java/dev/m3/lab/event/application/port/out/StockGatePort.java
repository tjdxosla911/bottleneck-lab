package dev.m3.lab.event.application.port.out;

/** A fast in-memory gate in front of the DB that admits at most {@code stock} distinct users. */
public interface StockGatePort {

    enum Admission { ADMITTED, SOLD_OUT, DUPLICATE }

    Admission admit(long productId, String userId);

    /** Undo an admission when a later step fails. */
    void release(long productId, String userId);

    long remaining(long productId);

    void reset(long productId, int stock);
}
