package cn.travelog.core;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

/** Redis-backed sessions; PostgreSQL remains the source of truth for users. */
@Component
public class CoreSessionStore {
    private static final Duration TTL = Duration.ofDays(7);
    private final StringRedisTemplate redis;

    public CoreSessionStore(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public String create(String userId) {
        String token = UUID.randomUUID().toString().replace("-", "");
        redis.opsForValue().set(key(token), userId, TTL);
        return token;
    }

    public Optional<String> userId(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        String userId = redis.opsForValue().get(key(token));
        return Optional.ofNullable(userId);
    }

    public void delete(String token) {
        if (token != null && !token.isBlank()) redis.delete(key(token));
    }

    private String key(String token) {
        return "core:session:" + token;
    }
}
