package cn.travelog.core;

import cn.travelog.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.travelog.core.CoreModels.*;

@Service
public class CoreMemoryService {
    private final CoreRepository repo;
    private final CoreCacheService cache;
    private final int defaultTtlHours;

    public CoreMemoryService(CoreRepository repo, CoreCacheService cache,
                             @Value("${travelog.share.ttl-hours:24}") int defaultTtlHours) {
        this.repo = repo;
        this.cache = cache;
        this.defaultTtlHours = defaultTtlHours;
    }

    public List<BoxRow> list(String userId) {
        return repo.boxesOf(userId);
    }

    public BoxRow create(String userId, String cityAdcode, String title) {
        CityRow city = repo.city(cityAdcode)
                .orElseThrow(() -> ApiException.notFound("CITY_404_01", "城市不存在"));
        String safeTitle = title == null || title.isBlank() ? "未命名回忆" : title.trim();
        return repo.createBox(userId, city, safeTitle);
    }

    public Map<String, Object> share(String userId, String boxId, Integer ttlHours) {
        BoxRow box = owned(userId, boxId);
        int hours = ttlHours == null ? defaultTtlHours : Math.max(1, Math.min(720, ttlHours));
        Instant expiresAt = Instant.now().plus(Duration.ofHours(hours));
        ShareLinkRow link = repo.createShareLink(box.id(), expiresAt);
        cache.cacheShareLink(link.token(), box.id(), Duration.ofHours(hours));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("token", link.token());
        m.put("url", "/s/" + link.token());
        m.put("expiresAt", link.expiresAt());
        return m;
    }

    public void revoke(String userId, String boxId) {
        owned(userId, boxId);
        repo.revokeShareLink(boxId);
    }

    public Map<String, Object> publicShare(String token) {
        String cachedBox = cache.shareLinkBox(token);
        ShareLinkRow link = repo.shareLink(token)
                .orElseThrow(() -> ApiException.notFound("SHARE_404_01", "分享链接不存在"));
        if (link.revokedAt() != null || link.expiresAt().isBefore(Instant.now())) {
            throw ApiException.notFound("SHARE_410_01", "分享链接已失效");
        }
        if (cachedBox == null) {
            cache.cacheShareLink(token, link.boxId(), Duration.between(Instant.now(), link.expiresAt()));
        }
        BoxRow box = repo.box(link.boxId())
                .orElseThrow(() -> ApiException.notFound("MEMORY_404_01", "回忆盒不存在"));
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("box", box);
        m.put("media", repo.mediaOf(box.id()));
        m.put("expiresAt", link.expiresAt());
        return m;
    }

    private BoxRow owned(String userId, String boxId) {
        BoxRow box = repo.box(boxId)
                .orElseThrow(() -> ApiException.notFound("MEMORY_404_01", "回忆盒不存在"));
        if (!box.ownerId().equals(userId)) {
            throw ApiException.forbidden("MEMORY_403_01", "无权操作该回忆盒");
        }
        return box;
    }
}
