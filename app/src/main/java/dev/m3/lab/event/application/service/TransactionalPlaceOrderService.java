package dev.m3.lab.event.application.service;

import dev.m3.lab.event.application.port.in.PlaceOrderUseCase;
import dev.m3.lab.event.application.port.out.LoadProductPort;
import dev.m3.lab.event.application.port.out.PaymentPort;
import dev.m3.lab.event.application.port.out.SaveOrderPort;
import dev.m3.lab.event.application.port.out.WriteStockPort;
import dev.m3.lab.event.domain.EventProduct;
import dev.m3.lab.event.domain.Order;
import dev.m3.lab.global.variant.Variant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * BEFORE — kept deliberately as it is often first written.
 * <ul>
 *   <li>The payment call sits inside the transaction, so each request holds a DB connection
 *       for the whole PG round trip: under a burst the pool is exhausted and every screen stalls.</li>
 *   <li>Stock is read, decreased in memory and written back: concurrent requests overwrite
 *       each other (lost update), so more units are sold than exist.</li>
 *   <li>Nothing stops the same user from ordering twice.</li>
 * </ul>
 * The domain rule itself ({@link EventProduct#decreased()}) is correct; the flaw is in the flow.
 */
@Service
public class TransactionalPlaceOrderService implements PlaceOrderUseCase {

    private final LoadProductPort loadProduct;
    private final PaymentPort payment;
    private final WriteStockPort writeStock;
    private final SaveOrderPort saveOrder;

    public TransactionalPlaceOrderService(LoadProductPort loadProduct, PaymentPort payment,
                                          WriteStockPort writeStock, SaveOrderPort saveOrder) {
        this.loadProduct = loadProduct;
        this.payment = payment;
        this.writeStock = writeStock;
        this.saveOrder = saveOrder;
    }

    @Override
    public Variant variant() {
        return Variant.BEFORE;
    }

    @Override
    @Transactional
    public void placeOrder(long productId, String userId) {
        EventProduct product = loadProduct.load(productId);
        EventProduct afterSale = product.decreased();
        payment.approve(userId, product.price());
        writeStock.overwriteStock(productId, afterSale.stock());
        saveOrder.save(new Order(productId, userId, Variant.BEFORE));
    }
}
