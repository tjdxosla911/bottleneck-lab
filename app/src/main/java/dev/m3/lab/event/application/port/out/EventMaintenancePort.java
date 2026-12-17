package dev.m3.lab.event.application.port.out;

import dev.m3.lab.global.variant.Variant;

public interface EventMaintenancePort {

    void resetProduct(long productId, int stock);

    Integer currentStock(long productId);

    long countOrders(long productId, Variant variant);
}
