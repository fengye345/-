package cn.travelog.core;

import java.time.Instant;

public interface LocationStateStore {
    record State(Instant firstAt, Instant lastAt, int points) {}

    State record(String userId, String cityAdcode, Instant capturedAt);

    State get(String userId, String cityAdcode);

    void clear(String userId, String cityAdcode);
}
