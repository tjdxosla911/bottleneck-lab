package dev.m3.lab.event.application.port.in;

/** Lab maintenance: reset before a run, read the outcome after it. */
public interface ManageEventUseCase {

    void reset(long productId, int stock);

    EventStats stats(long productId);

    record EventStats(Integer dbStock, long gateStock, long ordersBefore, long ordersAfter) {
    }
}
