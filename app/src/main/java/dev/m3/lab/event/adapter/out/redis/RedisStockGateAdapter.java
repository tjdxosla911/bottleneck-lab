package dev.m3.lab.event.adapter.out.redis;

import dev.m3.lab.event.application.port.out.StockGatePort;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

/** Duplicate check + stock decrement in one atomic Lua call: Redis runs scripts one at a time. */
@Component
class RedisStockGateAdapter implements StockGatePort {

    private static final DefaultRedisScript<Long> ADMIT = new DefaultRedisScript<>("""
            if redis.call('SISMEMBER', KEYS[2], ARGV[1]) == 1 then return -2 end
            local stock = tonumber(redis.call('GET', KEYS[1]) or '0')
            if stock <= 0 then return -1 end
            redis.call('SADD', KEYS[2], ARGV[1])
            return redis.call('DECR', KEYS[1])
            """, Long.class);

    private final StringRedisTemplate redis;

    RedisStockGateAdapter(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public Admission admit(long productId, String userId) {
        Long r = redis.execute(ADMIT, List.of(stockKey(productId), buyersKey(productId)), userId);
        if (r == null) throw new IllegalStateException("gate script returned nothing");
        if (r == -2) return Admission.DUPLICATE;
        if (r == -1) return Admission.SOLD_OUT;
        return Admission.ADMITTED;
    }

    @Override
    public void release(long productId, String userId) {
        redis.opsForSet().remove(buyersKey(productId), userId);
        redis.opsForValue().increment(stockKey(productId));
    }

    @Override
    public long remaining(long productId) {
        String v = redis.opsForValue().get(stockKey(productId));
        return v == null ? 0 : Long.parseLong(v);
    }

    @Override
    public void reset(long productId, int stock) {
        redis.delete(buyersKey(productId));
        redis.opsForValue().set(stockKey(productId), Integer.toString(stock));
    }

    private static String stockKey(long productId) {
        return "event:" + productId + ":stock";
    }

    private static String buyersKey(long productId) {
        return "event:" + productId + ":buyers";
    }
}
