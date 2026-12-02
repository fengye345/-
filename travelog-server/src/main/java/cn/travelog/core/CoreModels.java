package cn.travelog.core;

import java.time.Instant;

/** Small read models for the PostgreSQL-backed core slice. */
public final class CoreModels {
    private CoreModels() {}

    public record UserRow(String id, String phone, String nickname, boolean adult, Instant createdAt) {}
    public record CityRow(String adcode, String name, String province) {}
    public record VisitRow(String id, String userId, String cityAdcode, String cityName,
                           Instant arrivedAt, String method) {}
    public record BoxRow(String id, String ownerId, String cityAdcode, String cityName,
                         String title, String privacy, String status,
                         Instant createdAt, Instant updatedAt) {}
    public record MediaRow(String id, String boxId, String objectKey, Instant createdAt) {}
    public record ShareLinkRow(String id, String boxId, String token, Instant expiresAt, Instant revokedAt) {}
    public record ShareSessionRow(String id, String userId, String cityAdcode, String cityName,
                                  Instant expiresAt, String status, Instant createdAt) {}
    public record TeamRow(String id, String ownerId, String cityAdcode, String cityName, Instant createdAt) {}
    public record KnowledgeRow(String id, String cityAdcode, String cityName, String spot,
                               String content, String source, Instant updatedAt) {}
}
