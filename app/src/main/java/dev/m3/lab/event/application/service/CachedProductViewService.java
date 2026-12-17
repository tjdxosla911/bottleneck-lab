package dev.m3.lab.event.application.service;

import dev.m3.lab.event.application.port.in.ViewProductUseCase;
import dev.m3.lab.event.application.port.out.StockGatePort;
import dev.m3.lab.event.domain.EventProduct;
import dev.m3.lab.global.variant.Variant;
import org.springframework.stereotype.Service;

/** AFTER: product info from the catalog cache, live stock from the gate. No DB on the hot path. */
@Service
public class CachedProductViewService implements ViewProductUseCase {

    private final ProductCatalog catalog;
    private final StockGatePort gate;

    public CachedProductViewService(ProductCatalog catalog, StockGatePort gate) {
        this.catalog = catalog;
        this.gate = gate;
    }

    @Override
    public Variant variant() {
        return Variant.AFTER;
    }

    @Override
    public ProductView view(long productId) {
        EventProduct p = catalog.get(productId);
        return new ProductView(p.name(), p.price(), gate.remaining(productId));
    }
}
