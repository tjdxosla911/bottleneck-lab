package dev.m3.lab.event;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/lab/event")
public class EventLabController {

    static final long PRODUCT_ID = 1L;

    private final BeforeOrderService before;
    private final AfterOrderService after;
    private final StockGate gate;
    private final EventProductRepository productRepository;
    private final EventOrderRepository orderRepository;
    private final DataSource dataSource;
    private final String adminToken;

    public EventLabController(BeforeOrderService before, AfterOrderService after, StockGate gate,
                              EventProductRepository productRepository, EventOrderRepository orderRepository,
                              DataSource dataSource, @Value("${lab.admin-token:}") String adminToken) {
        this.before = before;
        this.after = after;
        this.gate = gate;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.dataSource = dataSource;
        this.adminToken = adminToken;
    }

    @PostMapping("/{variant}/order")
    public ResponseEntity<Map<String, String>> order(@PathVariable String variant, @RequestParam String userId) {
        try {
            if ("before".equals(variant)) before.order(PRODUCT_ID, userId);
            else after.order(PRODUCT_ID, userId);
            return ResponseEntity.ok(Map.of("result", "ORDERED"));
        } catch (SoldOutException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("result", "SOLD_OUT"));
        } catch (DuplicateOrderException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("result", "DUPLICATE"));
        }
    }

    /** The product detail page other visitors keep opening during the event. */
    @GetMapping("/{variant}/product")
    public Map<String, Object> product(@PathVariable String variant) {
        if ("before".equals(variant)) {
            EventProduct p = before.product(PRODUCT_ID);
            return Map.of("name", p.getName(), "price", p.getPrice(), "stock", p.getStock());
        }
        EventProduct p = after.product(PRODUCT_ID);
        return Map.of("name", p.getName(), "price", p.getPrice(), "stock", after.remaining(PRODUCT_ID));
    }

    /** Pool numbers only, no DB query: still answers while the pool is exhausted. */
    @GetMapping("/pool")
    public Map<String, Object> pool() throws SQLException {
        HikariPoolMXBean pool = dataSource.unwrap(HikariDataSource.class).getHikariPoolMXBean();
        return Map.of("dbActive", pool.getActiveConnections(), "dbWaiting", pool.getThreadsAwaitingConnection());
    }

    @GetMapping("/stats")
    public Map<String, Object> stats() throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("dbStock", productRepository.findById(PRODUCT_ID).map(EventProduct::getStock).orElse(null));
        m.put("redisStock", gate.remaining(PRODUCT_ID));
        m.put("ordersBefore", orderRepository.countByProductIdAndVariant(PRODUCT_ID, "before"));
        m.put("ordersAfter", orderRepository.countByProductIdAndVariant(PRODUCT_ID, "after"));
        HikariPoolMXBean pool = dataSource.unwrap(HikariDataSource.class).getHikariPoolMXBean();
        m.put("dbActive", pool.getActiveConnections());
        m.put("dbWaiting", pool.getThreadsAwaitingConnection());
        return m;
    }

    @PostMapping("/reset")
    @Transactional
    public ResponseEntity<Map<String, Object>> reset(@RequestHeader(value = "X-Lab-Token", defaultValue = "") String token,
                                                     @RequestParam(defaultValue = "100") int stock) {
        if (adminToken.isEmpty() || !MessageDigest.isEqual(
                adminToken.getBytes(StandardCharsets.UTF_8), token.getBytes(StandardCharsets.UTF_8))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        orderRepository.deleteByProductId(PRODUCT_ID);
        productRepository.resetStock(PRODUCT_ID, stock);
        gate.reset(PRODUCT_ID, stock);
        return ResponseEntity.ok(Map.of("stock", stock));
    }
}
