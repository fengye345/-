package cn.travelog.core;

import cn.travelog.common.ApiException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.travelog.core.CoreModels.*;

@Service
public class CoreTeamService {
    private final CoreRepository repo;
    private final CoreCacheService cache;

    public CoreTeamService(CoreRepository repo, CoreCacheService cache) {
        this.repo = repo;
        this.cache = cache;
    }

    public ShareSessionRow start(String userId, String cityAdcode) {
        UserRow user = repo.userById(userId)
                .orElseThrow(() -> ApiException.unauthorized("账号不存在"));
        if (!user.adult()) throw ApiException.forbidden("SHARE_403_02", "仅限成年人开启同城共享");
        CityRow city = repo.city(cityAdcode)
                .orElseThrow(() -> ApiException.notFound("CITY_404_01", "城市不存在"));
        if (repo.visitsOf(userId).stream().noneMatch(v -> v.cityAdcode().equals(cityAdcode))) {
            throw ApiException.forbidden("SHARE_403_01", "请先点亮该城市");
        }
        Instant expiresAt = Instant.now().plus(Duration.ofHours(24));
        ShareSessionRow session = repo.createShareSession(userId, city, expiresAt);
        cache.cacheShareSession(session.id(), Duration.ofHours(24));
        return session;
    }

    public List<Map<String, Object>> hall(String userId, String cityAdcode) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (ShareSessionRow s : repo.activeShareSessions(cityAdcode, Instant.now())) {
            if (s.userId().equals(userId)) continue;
            repo.userById(s.userId()).ifPresent(u -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("sessionId", s.id());
                m.put("userId", s.userId());
                m.put("nickname", u.nickname());
                m.put("cityAdcode", s.cityAdcode());
                m.put("expiresAt", s.expiresAt());
                result.add(m);
            });
        }
        return result;
    }

    public Map<String, Object> like(String userId, String sessionId, String targetUserId) {
        ShareSessionRow session = repo.shareSession(sessionId)
                .orElseThrow(() -> ApiException.notFound("SHARE_404_01", "共享会话不存在"));
        if (session.expiresAt().isBefore(Instant.now()) || !"ACTIVE".equals(session.status())) {
            throw ApiException.notFound("SHARE_410_01", "共享会话已结束");
        }
        if (userId.equals(targetUserId)) {
            throw ApiException.unprocessable("SHARE_422_01", "不能喜欢自己");
        }
        repo.userById(targetUserId)
                .orElseThrow(() -> ApiException.notFound("USER_404_01", "用户不存在"));
        boolean created = repo.like(sessionId, userId, targetUserId);
        if (!created) throw ApiException.conflict("SHARE_409_01", "已经表达过喜欢");
        boolean mutual = repo.mutualLike(sessionId, userId, targetUserId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("mutual", mutual);
        if (mutual) {
            CityRow city = repo.city(session.cityAdcode()).orElseThrow();
            TeamRow team = repo.createTeam(userId, city);
            repo.addTeamMember(team.id(), targetUserId);
            m.put("team", team);
        }
        return m;
    }
}
