package cn.travelog.core;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Redis-free test doubles so the PostgreSQL core slice can be tested without a Redis daemon. */
@TestConfiguration
public class CoreTestConfig {
    @Bean
    @Primary
    CoreSessionStore coreSessionStore() {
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
    CoreCacheService coreCacheService() {
        return new CoreCacheService(null) {
            private final Map<String, Long> quotas = new ConcurrentHashMap<>();
            private final Map<String, String> links = new ConcurrentHashMap<>();
            private final Map<String, String> sessions = new ConcurrentHashMap<>();
            private String currentCity;

            @Override
            public void setCurrentCity(String userId, String cityAdcode) {
                currentCity = cityAdcode;
            }

            @Override
            public String currentCity(String userId) {
                return currentCity;
            }

            @Override
            public long incrementAiQuota(String userId, int limit) {
                return quotas.merge(userId, 1L, Long::sum);
            }

            @Override
            public void cacheShareLink(String token, String boxId, java.time.Duration ttl) {
                links.put(token, boxId);
            }

            @Override
            public String shareLinkBox(String token) {
                return links.get(token);
            }

            @Override
            public void cacheShareSession(String sessionId, java.time.Duration ttl) {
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
    LocationStateStore locationStateStore() {
        return new LocationStateStore() {
            private State state;

            @Override
            public State record(String userId, String cityAdcode, Instant capturedAt) {
                if (state == null) state = new State(capturedAt, capturedAt, 1);
                else state = new State(state.firstAt(), capturedAt, state.points() + 1);
                return state;
            }

            @Override
            public State get(String userId, String cityAdcode) {
                return state;
            }

            @Override
            public void clear(String userId, String cityAdcode) {
                state = null;
            }
        };
    }
}
