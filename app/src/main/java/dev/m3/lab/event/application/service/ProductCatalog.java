package dev.m3.lab.event.application.service;

import dev.m3.lab.event.application.port.out.LoadProductPort;
import dev.m3.lab.event.domain.EventProduct;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Name and price never change during an event, so they are loaded once and kept.
 * The stock field of a cached product is stale by design: live stock comes from the gate.
 */
@Component
public class ProductCatalog {

    private final LoadProductPort loadProduct;
    private final Map<Long, EventProduct> cache = new ConcurrentHashMap<>();

    public ProductCatalog(LoadProductPort loadProduct) {
        this.loadProduct = loadProduct;
    }

    public EventProduct get(long productId) {
        return cache.computeIfAbsent(productId, loadProduct::load);
    }

    public void evict(long productId) {
        cache.remove(productId);
    }
}
