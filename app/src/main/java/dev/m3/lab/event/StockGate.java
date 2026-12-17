package dev.m3.lab.event;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Redis front gate for a limited event: duplicate check + stock decrement in one atomic Lua call.
 * Only as many requests as there is stock ever reach the database.
 */
@Component
public class StockGate {

    static final long DUPLICATE = -2;
    static final long SOLD_OUT = -1;

    private static final DefaultRedisScript<Long> TAKE = new DefaultRedisScript<>("""
            if redis.call('SISMEMBER', KEYS[2], ARGV[1]) == 1 then return -2 end
            local stock = tonumber(redis.call('GET', KEYS[1]) or '0')
            if stock <= 0 then return -1 end
            redis.call('SADD', KEYS[2], ARGV[1])
            return redis.call('DECR', KEYS[1])
            """, Long.class);

    private final StringRedisTemplate redis;

    public StockGate(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /** @return remaining stock (>= 0), or SOLD_OUT / DUPLICATE */
    public long take(Long productId, String userId) {
        return redis.execute(TAKE, List.of(stockKey(productId), buyersKey(productId)), userId);
    }

    /** Gives the unit back when a later step (payment, DB) fails. */
    public void giveBack(Long productId, String userId) {
        redis.opsForSet().remove(buyersKey(productId), userId);
        redis.opsForValue().increment(stockKey(productId));
    }

    public long remaining(Long productId) {
        String v = redis.opsForValue().get(stockKey(productId));
        return v == null ? 0 : Long.parseLong(v);
    }

    public void reset(Long productId, int stock) {
        redis.delete(buyersKey(productId));
        redis.opsForValue().set(stockKey(productId), Integer.toString(stock));
    }

    private static String stockKey(Long productId) {
        return "event:" + productId + ":stock";
    }

    private static String buyersKey(Long productId) {
        return "event:" + productId + ":buyers";
    }
}
