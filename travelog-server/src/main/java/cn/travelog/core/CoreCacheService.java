package cn.travelog.core;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDate;

/** Redis use-cases that are not login sessions. */
@Component
public class CoreCacheService {
    private final StringRedisTemplate redis;

    public CoreCacheService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    public void setCurrentCity(String userId, String cityAdcode) {
        redis.opsForValue().set("core:city:" + userId, cityAdcode, Duration.ofHours(2));
    }

    public String currentCity(String userId) {
        return redis.opsForValue().get("core:city:" + userId);
    }

    public long incrementAiQuota(String userId, int limit) {
        String key = "core:ai:quota:" + userId + ":" + LocalDate.now();
        Long count = redis.opsForValue().increment(key);
        if (count != null && count == 1) redis.expire(key, Duration.ofHours(26));
        return count == null ? 1 : count;
    }

    public void cacheShareLink(String token, String boxId, Duration ttl) {
        redis.opsForValue().set("core:share:link:" + token, boxId, ttl);
    }

    public String shareLinkBox(String token) {
        return redis.opsForValue().get("core:share:link:" + token);
    }

    public void cacheShareSession(String sessionId, Duration ttl) {
        redis.opsForValue().set("core:share:session:" + sessionId, "ACTIVE", ttl);
    }

    public boolean shareSessionActive(String sessionId) {
        return Boolean.TRUE.equals(redis.hasKey("core:share:session:" + sessionId));
    }
}
