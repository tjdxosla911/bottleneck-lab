package dev.m3.lab.event.application.service;

import dev.m3.lab.event.application.port.in.PlaceOrderUseCase;
import dev.m3.lab.event.application.port.out.ConfirmOrderPort;
import dev.m3.lab.event.application.port.out.PaymentPort;
import dev.m3.lab.event.application.port.out.StockGatePort;
import dev.m3.lab.event.application.port.out.StockGatePort.Admission;
import dev.m3.lab.event.domain.DuplicateOrderException;
import dev.m3.lab.event.domain.Order;
import dev.m3.lab.event.domain.SoldOutException;
import dev.m3.lab.global.variant.Variant;
import org.springframework.stereotype.Service;

/**
 * AFTER.
 * <ol>
 *   <li>The gate admits at most {@code stock} distinct users, atomically, in about a millisecond.
 *       Everyone else is rejected without ever touching the DB.</li>
 *   <li>Payment runs with no transaction open, so no connection waits on the PG.</li>
 *   <li>A short, atomic confirm (conditional UPDATE + INSERT) is the final guard against overselling.</li>
 *   <li>Any failure after admission gives the unit back (compensation).</li>
 * </ol>
 */
@Service
public class GatedPlaceOrderService implements PlaceOrderUseCase {

    private final StockGatePort gate;
    private final PaymentPort payment;
    private final ConfirmOrderPort confirmOrder;
    private final ProductCatalog catalog;

    public GatedPlaceOrderService(StockGatePort gate, PaymentPort payment,
                                  ConfirmOrderPort confirmOrder, ProductCatalog catalog) {
        this.gate = gate;
        this.payment = payment;
        this.confirmOrder = confirmOrder;
        this.catalog = catalog;
    }

    @Override
    public Variant variant() {
        return Variant.AFTER;
    }

    @Override
    public void placeOrder(long productId, String userId) {
        Admission admission = gate.admit(productId, userId);
        switch (admission) {
            case DUPLICATE -> throw new DuplicateOrderException();
            case SOLD_OUT -> throw new SoldOutException();
            case ADMITTED -> { }
        }
        try {
            payment.approve(userId, catalog.get(productId).price());
            if (!confirmOrder.confirm(new Order(productId, userId, Variant.AFTER))) {
                throw new SoldOutException();
            }
        } catch (RuntimeException e) {
            gate.release(productId, userId);
            throw e;
        }
    }
}
