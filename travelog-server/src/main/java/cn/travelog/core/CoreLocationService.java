package cn.travelog.core;

import cn.travelog.common.ApiException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.travelog.core.CoreModels.*;

@Service
public class CoreLocationService {
    private static final int MINUTES = 30;
    private static final int POINTS = 2;
    private static final double MAX_ACCURACY_METERS = 500;

    private final CoreRepository repo;
    private final LocationStateStore locations;
    private final CoreCacheService cache;

    public CoreLocationService(CoreRepository repo, LocationStateStore locations, CoreCacheService cache) {
        this.repo = repo;
        this.locations = locations;
        this.cache = cache;
    }

    public Map<String, Object> observe(String userId, String cityAdcode, double accuracy,
                                       Instant capturedAt) {
        if (accuracy > MAX_ACCURACY_METERS) {
            throw ApiException.unprocessable("LOCATION_422_01", "定位精度不足，请移动到开阔区域");
        }
        CityRow city = repo.city(cityAdcode)
                .orElseThrow(() -> ApiException.notFound("CITY_404_01", "城市不存在"));
        Instant now = capturedAt == null ? Instant.now() : capturedAt;
        Instant dayStart = LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);
        boolean already = repo.hasVisitOnDate(userId, cityAdcode, dayStart, dayStart.plus(Duration.ofDays(1)));
        if (already) {
            return result(true, true, city, null, 100, 0);
        }
        LocationStateStore.State state = locations.record(userId, cityAdcode, now);
        long minutes = Duration.between(state.firstAt(), state.lastAt()).toMinutes();
        int progress = (int) Math.min(100, Math.min(100, minutes * 100 / MINUTES));
        if (state.points() >= POINTS && minutes >= MINUTES) {
            VisitRow visit = repo.addVisit(userId, city, state.firstAt(), "AUTO");
            locations.clear(userId, cityAdcode);
            cache.setCurrentCity(userId, cityAdcode);
            return result(true, false, city, visit, 100, minutes);
        }
        return result(false, false, city, null, progress, minutes);
    }

    public Map<String, Object> manual(String userId, String cityAdcode) {
        CityRow city = repo.city(cityAdcode)
                .orElseThrow(() -> ApiException.notFound("CITY_404_01", "城市不存在"));
        Instant dayStart = LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);
        boolean already = repo.hasVisitOnDate(userId, cityAdcode, dayStart, dayStart.plus(Duration.ofDays(1)));
        VisitRow visit = already ? null : repo.addVisit(userId, city, Instant.now(), "MANUAL");
        if (!already) cache.setCurrentCity(userId, cityAdcode);
        return result(true, already, city, visit, 100, 0);
    }

    public List<VisitRow> visits(String userId) {
        return repo.visitsOf(userId);
    }

    private Map<String, Object> result(boolean lit, boolean already, CityRow city,
                                       VisitRow visit, int progress, long minutes) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("lit", lit);
        m.put("already", already);
        m.put("city", Map.of("adcode", city.adcode(), "name", city.name(), "province", city.province()));
        m.put("visit", visit);
        m.put("progress", progress);
        m.put("minutes", minutes);
        return m;
    }
}
