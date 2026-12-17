package dev.m3.lab.event;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * AFTER:
 * 1) Redis gate (atomic Lua): losers and duplicates are rejected in ~1ms without touching the DB;
 * 2) payment runs OUTSIDE any transaction, so no DB connection waits on the PG;
 * 3) a short transaction with a conditional UPDATE is the final guard against overselling;
 * 4) the product page reads cached product info + Redis stock, not the DB.
 */
@Service
public class AfterOrderService {

    private final StockGate gate;
    private final FakePaymentGateway paymentGateway;
    private final EventProductRepository productRepository;
    private final EventOrderRepository orderRepository;
    private final TransactionTemplate tx;
    private final Map<Long, EventProduct> productCache = new ConcurrentHashMap<>();

    public AfterOrderService(StockGate gate, FakePaymentGateway paymentGateway,
                             EventProductRepository productRepository, EventOrderRepository orderRepository,
                             PlatformTransactionManager txManager) {
        this.gate = gate;
        this.paymentGateway = paymentGateway;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.tx = new TransactionTemplate(txManager);
    }

    public void order(Long productId, String userId) {
        long left = gate.take(productId, userId);
        if (left == StockGate.DUPLICATE) throw new DuplicateOrderException();
        if (left == StockGate.SOLD_OUT) throw new SoldOutException();
        try {
            paymentGateway.approve(userId, product(productId).getPrice());
            tx.executeWithoutResult(s -> {
                if (productRepository.decreaseIfAvailable(productId) == 0) {
                    throw new SoldOutException();
                }
                orderRepository.save(new EventOrder(productId, userId, "after"));
            });
        } catch (RuntimeException e) {
            gate.giveBack(productId, userId);
            throw e;
        }
    }

    /** Name and price never change during the event, so they are cached; stock comes from Redis. */
    public EventProduct product(Long productId) {
        return productCache.computeIfAbsent(productId, id -> productRepository.findById(id).orElseThrow());
    }

    public long remaining(Long productId) {
        return gate.remaining(productId);
    }
}
