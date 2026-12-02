package cn.travelog.core;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class CoreCoreTest {

    private static final CoreModels.CityRow HANGZHOU =
            new CoreModels.CityRow("330100", "杭州", "浙江省");

    private static class FakeRepo extends CoreRepository {
        CoreModels.VisitRow visit;
        boolean visitToday;

        FakeRepo() { super(null); }

        @Override
        public java.util.Optional<CoreModels.CityRow> city(String adcode) {
            return "330100".equals(adcode) ? java.util.Optional.of(HANGZHOU) : java.util.Optional.empty();
        }

        @Override
        public boolean hasVisitOnDate(String userId, String cityAdcode, Instant start, Instant end) {
            return visitToday;
        }

        @Override
        public CoreModels.VisitRow addVisit(String userId, CoreModels.CityRow city, Instant at, String method) {
            visit = new CoreModels.VisitRow("v1", userId, city.adcode(), city.name(), at, method);
            return visit;
        }

        @Override
        public List<CoreModels.KnowledgeRow> knowledgeByCity(String cityAdcode) {
            return List.of(new CoreModels.KnowledgeRow("k1", "330100", "杭州", "西湖",
                    "西湖适合步行与骑行，节假日建议错峰。", "官方资料", Instant.now()));
        }
    }

    private static class FakeCache extends CoreCacheService {
        long used;
        FakeCache() { super(null); }

        @Override
        public void setCurrentCity(String userId, String cityAdcode) { /* no-op */ }

        @Override
        public long incrementAiQuota(String userId, int limit) { return ++used; }
    }

    private static class FakeLocationStore implements LocationStateStore {
        State state;

        @Override
        public State record(String userId, String cityAdcode, Instant capturedAt) {
            if (state == null) state = new State(capturedAt, capturedAt, 1);
            else state = new State(state.firstAt(), capturedAt, state.points() + 1);
            return state;
        }

        @Override
        public State get(String userId, String cityAdcode) { return state; }

        @Override
        public void clear(String userId, String cityAdcode) { state = null; }
    }

    @Test
    void lightsAfterThirtyMinutesAndTwoPoints() {
        FakeRepo repo = new FakeRepo();
        FakeLocationStore store = new FakeLocationStore();
        CoreLocationService service = new CoreLocationService(repo, store, new FakeCache());
        Instant start = Instant.now().minusSeconds(31 * 60);

        service.observe("u1", "330100", 30, start);
        Map<String, Object> result = service.observe("u1", "330100", 20, Instant.now());

        assertThat(result.get("lit")).isEqualTo(true);
        assertThat(result.get("already")).isEqualTo(false);
        assertThat(repo.visit).isNotNull();
        assertThat(repo.visit.method()).isEqualTo("AUTO");
    }

    @Test
    void doesNotLightBeforeThreshold() {
        FakeRepo repo = new FakeRepo();
        FakeLocationStore store = new FakeLocationStore();
        CoreLocationService service = new CoreLocationService(repo, store, new FakeCache());

        Map<String, Object> result = service.observe("u1", "330100", 20, Instant.now());

        assertThat(result.get("lit")).isEqualTo(false);
        assertThat(repo.visit).isNull();
    }

    @Test
    void ragReturnsNoAnswerWithoutKnowledgeMatch() {
        FakeRepo repo = new FakeRepo();
        CoreRagService rag = new CoreRagService(repo, new FakeCache(), 10);

        Map<String, Object> result = rag.ask("u1", "330100", "附近有什么餐厅");

        assertThat(result.get("noAnswer")).isEqualTo(true);
        assertThat((List<?>) result.get("citations")).isEmpty();
    }

    @Test
    void ragReturnsCitationForMatchedKnowledge() {
        FakeRepo repo = new FakeRepo();
        CoreRagService rag = new CoreRagService(repo, new FakeCache(), 10);

        Map<String, Object> result = rag.ask("u1", "330100", "西湖怎么玩");

        assertThat(result.get("noAnswer")).isEqualTo(false);
        assertThat((List<?>) result.get("citations")).isNotEmpty();
    }
}
