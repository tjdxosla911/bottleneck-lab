package dev.m3.lab.event.application.service;

import dev.m3.lab.event.application.port.in.ManageEventUseCase;
import dev.m3.lab.event.application.port.in.PoolStatusQuery;
import dev.m3.lab.event.application.port.out.ConnectionPoolPort;
import dev.m3.lab.event.application.port.out.EventMaintenancePort;
import dev.m3.lab.event.application.port.out.StockGatePort;
import dev.m3.lab.shared.Variant;
import org.springframework.stereotype.Service;

@Service
public class EventMaintenanceService implements ManageEventUseCase, PoolStatusQuery {

    private final EventMaintenancePort store;
    private final StockGatePort gate;
    private final ProductCatalog catalog;
    private final ConnectionPoolPort pool;

    public EventMaintenanceService(EventMaintenancePort store, StockGatePort gate,
                                   ProductCatalog catalog, ConnectionPoolPort pool) {
        this.store = store;
        this.gate = gate;
        this.catalog = catalog;
        this.pool = pool;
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

    @Override
    public PoolStatus poolStatus() {
        return pool.status();
    }
}
