package cn.travelog.core;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/** Location accumulation is short-lived, so Redis TTL is the natural store. */
@Component
public class RedisLocationStateStore implements LocationStateStore {
    private static final Duration TTL = Duration.ofHours(3);
    private final StringRedisTemplate redis;

    public RedisLocationStateStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @Override
    public State record(String userId, String cityAdcode, Instant capturedAt) {
        String key = key(userId, cityAdcode);
        Map<Object, Object> raw = redis.opsForHash().entries(key);
        Instant first = raw.get("first") == null ? capturedAt : Instant.parse((String) raw.get("first"));
        int points = raw.get("points") == null ? 1 : Integer.parseInt((String) raw.get("points")) + 1;
        redis.opsForHash().put(key, "first", first.toString());
        redis.opsForHash().put(key, "last", capturedAt.toString());
        redis.opsForHash().put(key, "points", Integer.toString(points));
        redis.expire(key, TTL);
        return new State(first, capturedAt, points);
    }

    @Override
    public State get(String userId, String cityAdcode) {
        Map<Object, Object> raw = redis.opsForHash().entries(key(userId, cityAdcode));
        if (raw.isEmpty()) return null;
        return new State(Instant.parse((String) raw.get("first")),
                Instant.parse((String) raw.get("last")),
                Integer.parseInt((String) raw.get("points")));
    }

    @Override
    public void clear(String userId, String cityAdcode) {
        redis.delete(key(userId, cityAdcode));
    }

    private String key(String userId, String cityAdcode) {
        return "core:loc:" + userId + ":" + cityAdcode;
    }
}
