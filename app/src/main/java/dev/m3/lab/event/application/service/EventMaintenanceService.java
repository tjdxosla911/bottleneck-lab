package dev.m3.lab.event.application.service;

import dev.m3.lab.event.application.port.in.ManageEventUseCase;
import dev.m3.lab.event.application.port.out.EventMaintenancePort;
import dev.m3.lab.event.application.port.out.StockGatePort;
import dev.m3.lab.global.variant.Variant;
import org.springframework.stereotype.Service;

@Service
public class EventMaintenanceService implements ManageEventUseCase {

    private final EventMaintenancePort store;
    private final StockGatePort gate;
    private final ProductCatalog catalog;

    public EventMaintenanceService(EventMaintenancePort store, StockGatePort gate,
                                   ProductCatalog catalog) {
        this.store = store;
        this.gate = gate;
        this.catalog = catalog;
    }

    @Override
    public void reset(long productId, int stock) {
        store.resetProduct(productId, stock);
        gate.reset(productId, stock);
        catalog.evict(productId);
    }

    @Override
    public EventStats stats(long productId) {
        return new EventStats(store.currentStock(productId), gate.remaining(productId),
                store.countOrders(productId, Variant.BEFORE), store.countOrders(productId, Variant.AFTER));
    }
}
