package cn.travelog.core;

import cn.travelog.common.ApiResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.Map;

@RestController
@RequestMapping("/api/v2")
public class CoreHealthController {
    private final JdbcTemplate jdbc;
    private final DataSource dataSource;

    public CoreHealthController(JdbcTemplate jdbc, DataSource dataSource) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        Integer one = jdbc.queryForObject("SELECT 1", Integer.class);
        String store = "unknown";
        try (Connection connection = dataSource.getConnection()) {
            store = connection.getMetaData().getDatabaseProductName();
        } catch (Exception ignored) {
            // health still reports db=down below
        }
        return ApiResponse.ok(Map.of("store", store, "db", one != null && one == 1 ? "up" : "down"));
    }
}
