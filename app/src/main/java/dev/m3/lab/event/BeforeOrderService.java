package dev.m3.lab.event;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * BEFORE: the order flow as it is often first written.
 * - read stock, call the payment gateway, then decrement: all inside one transaction,
 *   so every request holds a DB connection for the whole PG round trip (pool exhaustion);
 * - the decrement is read-modify-write without a lock (lost update -> overselling);
 * - nothing stops the same user from ordering twice.
 */
@Service
public class BeforeOrderService {

    private final EventProductRepository productRepository;
    private final EventOrderRepository orderRepository;
    private final FakePaymentGateway paymentGateway;

    public BeforeOrderService(EventProductRepository productRepository,
                              EventOrderRepository orderRepository,
                              FakePaymentGateway paymentGateway) {
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.paymentGateway = paymentGateway;
    }

    @Transactional
    public void order(Long productId, String userId) {
        EventProduct product = productRepository.findById(productId).orElseThrow();
        if (product.getStock() <= 0) {
            throw new SoldOutException();
        }
        paymentGateway.approve(userId, product.getPrice());
        product.decrease();
        orderRepository.save(new EventOrder(productId, userId, "before"));
    }

    @Transactional(readOnly = true)
    public EventProduct product(Long productId) {
        return productRepository.findById(productId).orElseThrow();
    }
}
