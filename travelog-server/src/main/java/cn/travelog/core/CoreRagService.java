package cn.travelog.core;

import cn.travelog.common.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static cn.travelog.core.CoreModels.CityRow;
import static cn.travelog.core.CoreModels.KnowledgeRow;

@Service
public class CoreRagService {
    private final CoreRepository repo;
    private final CoreCacheService cache;
    private final int dailyQuota;

    public CoreRagService(CoreRepository repo, CoreCacheService cache,
                          @Value("${travelog.ai.daily-quota:10}") int dailyQuota) {
        this.repo = repo;
        this.cache = cache;
        this.dailyQuota = dailyQuota;
    }

    public Map<String, Object> ask(String userId, String cityAdcode, String question) {
        if (question == null || question.isBlank()) {
            throw ApiException.unprocessable("AI_422_01", "问题不能为空");
        }
        long used = cache.incrementAiQuota(userId, dailyQuota);
        if (used > dailyQuota) {
            throw ApiException.tooMany("AI_429_01", "今日 AI 额度已用完");
        }
        CityRow city = repo.city(cityAdcode)
                .orElseThrow(() -> ApiException.notFound("CITY_404_01", "城市不存在"));
        List<KnowledgeRow> candidates = repo.knowledgeByCity(cityAdcode);
        List<Scored> ranked = new ArrayList<>();
        for (KnowledgeRow row : candidates) {
            int score = score(question, row);
            if (score > 0) ranked.add(new Scored(row, score));
        }
        ranked.sort(Comparator.comparingInt(Scored::score).reversed());

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("quota", Map.of("used", used, "limit", dailyQuota, "remaining", Math.max(0, dailyQuota - used)));
        if (ranked.isEmpty()) {
            m.put("noAnswer", true);
            m.put("answer", "暂无可核验信息。当前知识库没有与该问题直接相关的城市/景区资料，我不会编造路线、餐厅或营业信息。");
            m.put("citations", List.of());
            return m;
        }

        KnowledgeRow top = ranked.get(0).row();
        StringBuilder answer = new StringBuilder();
        answer.append("根据可核验资料（").append(city.name()).append("）：").append(top.content());
        List<Map<String, Object>> citations = new ArrayList<>();
        citations.add(citation(top));
        if (ranked.size() > 1) {
            KnowledgeRow second = ranked.get(1).row();
            answer.append("\n补充：").append(second.content());
            citations.add(citation(second));
        }
        answer.append("\n以上为知识库资料，不含实时客流、营业状态或票价承诺；出行前请以官方公告为准。");
        m.put("noAnswer", false);
        m.put("answer", answer.toString());
        m.put("citations", citations);
        return m;
    }

    private Map<String, Object> citation(KnowledgeRow row) {
        Map<String, Object> c = new LinkedHashMap<>();
        c.put("spot", row.spot());
        c.put("source", row.source());
        c.put("updatedAt", row.updatedAt());
        return c;
    }

    private int score(String question, KnowledgeRow row) {
        String text = row.spot() + row.content();
        int score = 0;
        for (String term : terms(question)) {
            if (text.contains(term)) score += Math.min(4, term.length());
        }
        if (question.contains(row.spot())) score += 10;
        return score;
    }

    private List<String> terms(String question) {
        String cleaned = question.replaceAll("[\\p{Punct}\\s，。！？、：；（）【】“”‘’]", "");
        List<String> terms = new ArrayList<>();
        for (int len = 2; len <= 6; len++) {
            for (int i = 0; i + len <= cleaned.length(); i++) {
                terms.add(cleaned.substring(i, i + len));
            }
        }
        terms.add(cleaned);
        return terms;
    }

    private record Scored(KnowledgeRow row, int score) {}
}
