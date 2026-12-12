package dev.herald.ingest;

import java.time.Duration;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import dev.herald.config.HeraldProperties;

/**
 * First line of dedup: producers retry, and we don't want the same event
 * routed twice. The unique (event_id, rule_id) constraint on notifications
 * is the backstop if Redis loses the key.
 */
@Component
public class IdempotencyGuard {

    private static final String PREFIX = "herald:evt:";

    private final StringRedisTemplate redis;
    private final Duration ttl;

    public IdempotencyGuard(StringRedisTemplate redis, HeraldProperties props) {
        this.redis = redis;
        this.ttl = props.idempotencyTtl();
    }

    /** @return true if this is the first time we've seen the id */
    public boolean claim(String eventId) {
        Boolean ok = redis.opsForValue().setIfAbsent(PREFIX + eventId, "1", ttl);
        return Boolean.TRUE.equals(ok);
    }

    /** Called when publishing failed, so the producer's retry isn't treated as a duplicate. */
    public void release(String eventId) {
        redis.delete(PREFIX + eventId);
    }
}
