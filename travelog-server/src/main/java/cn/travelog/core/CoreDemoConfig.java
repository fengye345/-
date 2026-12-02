package cn.travelog.core;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Demo-only adapters: H2 keeps the SQL path, these keep Redis out of the
 * local demo. Production uses the Redis components in this package.
 */
@Configuration
@Profile("demo")
public class CoreDemoConfig {

    @Bean
    @Primary
    CoreSessionStore demoSessionStore() {
        return new CoreSessionStore(null) {
            private final Map<String, String> tokens = new ConcurrentHashMap<>();

            @Override
            public String create(String userId) {
                String token = UUID.randomUUID().toString();
                tokens.put(token, userId);
                return token;
            }

            @Override
            public Optional<String> userId(String token) {
                return Optional.ofNullable(tokens.get(token));
            }

            @Override
            public void delete(String token) {
                tokens.remove(token);
            }
        };
    }

    @Bean
    @Primary
    CoreCacheService demoCacheService() {
        return new CoreCacheService(null) {
            private final Map<String, Long> quotas = new ConcurrentHashMap<>();
            private final Map<String, String> links = new ConcurrentHashMap<>();
            private final Map<String, String> sessions = new ConcurrentHashMap<>();
            private final Map<String, String> cities = new ConcurrentHashMap<>();

            @Override
            public void setCurrentCity(String userId, String cityAdcode) {
                cities.put(userId, cityAdcode);
            }

            @Override
            public String currentCity(String userId) {
                return cities.get(userId);
            }

            @Override
            public long incrementAiQuota(String userId, int limit) {
                return quotas.merge(userId, 1L, Long::sum);
            }

            @Override
            public void cacheShareLink(String token, String boxId, Duration ttl) {
                links.put(token, boxId);
            }

            @Override
            public String shareLinkBox(String token) {
                return links.get(token);
            }

            @Override
            public void cacheShareSession(String sessionId, Duration ttl) {
                sessions.put(sessionId, "ACTIVE");
            }

            @Override
            public boolean shareSessionActive(String sessionId) {
                return sessions.containsKey(sessionId);
            }
        };
    }

    @Bean
    @Primary
    LocationStateStore demoLocationStateStore() {
        return new LocationStateStore() {
            private final Map<String, State> states = new ConcurrentHashMap<>();

            @Override
            public State record(String userId, String cityAdcode, Instant capturedAt) {
                String key = userId + ":" + cityAdcode;
                State old = states.get(key);
                State next = old == null
                        ? new State(capturedAt, capturedAt, 1)
                        : new State(old.firstAt(), capturedAt, old.points() + 1);
                states.put(key, next);
                return next;
            }

            @Override
            public State get(String userId, String cityAdcode) {
                return states.get(userId + ":" + cityAdcode);
            }

            @Override
            public void clear(String userId, String cityAdcode) {
                states.remove(userId + ":" + cityAdcode);
            }
        };
    }
}
