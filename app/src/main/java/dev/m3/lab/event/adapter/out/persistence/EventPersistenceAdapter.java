package dev.m3.lab.event.adapter.out.persistence;

import dev.m3.lab.event.application.port.out.*;
import dev.m3.lab.event.domain.DuplicateOrderException;
import dev.m3.lab.event.domain.EventProduct;
import dev.m3.lab.event.domain.Order;
import dev.m3.lab.global.variant.Variant;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

/** Driven adapter: maps between the domain and JPA. Entities never leave this package. */
@Component
class EventPersistenceAdapter implements LoadProductPort, WriteStockPort, SaveOrderPort,
        ConfirmOrderPort, EventMaintenancePort {

    private final EventProductJpaRepository products;
    private final EventOrderJpaRepository orders;

    EventPersistenceAdapter(EventProductJpaRepository products, EventOrderJpaRepository orders) {
        this.products = products;
        this.orders = orders;
    }

    @Override
    @Transactional(readOnly = true)
    public EventProduct load(long productId) {
        EventProductJpaEntity e = products.findById(productId)
                .orElseThrow(() -> new NoSuchElementException("product " + productId));
        return new EventProduct(e.getId(), e.getName(), e.getPrice(), e.getStock());
    }

    @Override
    @Transactional
    public void overwriteStock(long productId, int stock) {
        products.overwriteStock(productId, stock);
    }

    @Override
    @Transactional
    public void save(Order order) {
        orders.save(new EventOrderJpaEntity(order.productId(), order.userId(), order.variant().key()));
    }

    @Override
    @Transactional
    public boolean confirm(Order order) {
        if (products.decreaseIfAvailable(order.productId()) == 0) {
            return false;
        }
        try {
            orders.saveAndFlush(new EventOrderJpaEntity(order.productId(), order.userId(), order.variant().key()));
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateOrderException(); // unique index hit: the stock decrement above rolls back with it
        }
        return true;
    }

    @Override
    @Transactional
    public void resetProduct(long productId, int stock) {
        orders.deleteAllByProductId(productId);
        products.overwriteStock(productId, stock);
    }

    @Override
    @Transactional(readOnly = true)
    public Integer currentStock(long productId) {
        return products.findById(productId).map(EventProductJpaEntity::getStock).orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public long countOrders(long productId, Variant variant) {
        return orders.countByProductIdAndVariant(productId, variant.key());
    }
}
