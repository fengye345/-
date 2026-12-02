package cn.travelog.core;

import cn.travelog.common.ApiResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v2")
public class CoreHealthController {
    private final JdbcTemplate jdbc;

    public CoreHealthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        Integer one = jdbc.queryForObject("SELECT 1", Integer.class);
        return ApiResponse.ok(Map.of("store", "postgresql", "db", one != null && one == 1 ? "up" : "down"));
    }
}
