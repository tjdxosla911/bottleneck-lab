package dev.m3.lab.event.application.service;

import dev.m3.lab.event.application.port.out.ConfirmOrderPort;
import dev.m3.lab.event.application.port.out.LoadProductPort;
import dev.m3.lab.event.application.port.out.PaymentPort;
import dev.m3.lab.event.application.port.out.StockGatePort;
import dev.m3.lab.event.domain.DuplicateOrderException;
import dev.m3.lab.event.domain.EventProduct;
import dev.m3.lab.event.domain.Order;
import dev.m3.lab.event.domain.SoldOutException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The use case tested through its ports with in-memory fakes: no Spring, no DB, no Redis. */
class GatedPlaceOrderServiceTest {

    private static final long PRODUCT = 1L;

    private final InMemoryGate gate = new InMemoryGate();
    private final RecordingStore store = new RecordingStore();
    private final AtomicInteger paymentsFailing = new AtomicInteger();
    private final PaymentPort payment = (user, amount) -> {
        if (paymentsFailing.get() > 0) throw new IllegalStateException("PG down");
    };
    private final LoadProductPort products = id -> new EventProduct(id, "shoes", 99_000, 100);

    private GatedPlaceOrderService service(int stock) {
        gate.reset(PRODUCT, stock);
        store.stock.set(stock);
        return new GatedPlaceOrderService(gate, payment, store, new ProductCatalog(products));
    }

    @Test
    void never_sells_more_than_the_stock_under_concurrency() throws Exception {
        GatedPlaceOrderService service = service(100);
        AtomicInteger sold = new AtomicInteger();
        AtomicInteger soldOut = new AtomicInteger();

        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < 1_000; i++) {
                String user = "user-" + i;
                futures.add(pool.submit(() -> {
                    try {
                        service.placeOrder(PRODUCT, user);
                        sold.incrementAndGet();
                    } catch (SoldOutException e) {
                        soldOut.incrementAndGet();
                    }
                }));
            }
            for (Future<?> f : futures) f.get();
        }

        assertThat(sold.get()).isEqualTo(100);
        assertThat(soldOut.get()).isEqualTo(900);
        assertThat(store.orders).hasSize(100);
        assertThat(gate.remaining(PRODUCT)).isZero();
    }

    @Test
    void the_same_user_cannot_order_twice() {
        GatedPlaceOrderService service = service(10);
        service.placeOrder(PRODUCT, "kim");

        assertThatThrownBy(() -> service.placeOrder(PRODUCT, "kim")).isInstanceOf(DuplicateOrderException.class);
        assertThat(store.orders).hasSize(1);
    }

    @Test
    void a_failed_payment_gives_the_unit_back() {
        GatedPlaceOrderService service = service(1);
        paymentsFailing.set(1);

        assertThatThrownBy(() -> service.placeOrder(PRODUCT, "kim")).isInstanceOf(IllegalStateException.class);

        assertThat(gate.remaining(PRODUCT)).isEqualTo(1);
        paymentsFailing.set(0);
        service.placeOrder(PRODUCT, "kim");
        assertThat(store.orders).hasSize(1);
    }

    /** Same contract as the Redis adapter: atomic per call. */
    static class InMemoryGate implements StockGatePort {
        private final AtomicInteger stock = new AtomicInteger();
        private final Set<String> buyers = new HashSet<>();

        @Override
        public synchronized Admission admit(long productId, String userId) {
            if (buyers.contains(userId)) return Admission.DUPLICATE;
            if (stock.get() <= 0) return Admission.SOLD_OUT;
            buyers.add(userId);
            stock.decrementAndGet();
            return Admission.ADMITTED;
        }

        @Override
        public synchronized void release(long productId, String userId) {
            buyers.remove(userId);
            stock.incrementAndGet();
        }

        @Override
        public long remaining(long productId) {
            return stock.get();
        }

        @Override
        public synchronized void reset(long productId, int s) {
            buyers.clear();
            stock.set(s);
        }
    }

    static class RecordingStore implements ConfirmOrderPort {
        final AtomicInteger stock = new AtomicInteger();
        final List<Order> orders = new CopyOnWriteArrayList<>();

        @Override
        public synchronized boolean confirm(Order order) {
            if (stock.get() <= 0) return false;
            stock.decrementAndGet();
            orders.add(order);
            return true;
        }
    }
}
