package cn.travelog.core;

import cn.travelog.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v2")
public class CoreTeamController {
    private final CoreTeamService teams;

    public CoreTeamController(CoreTeamService teams) {
        this.teams = teams;
    }

    public record StartShare(@NotBlank String cityAdcode) {}
    public record LikeRequest(@NotBlank String targetUserId) {}

    @PostMapping("/share-sessions")
    public ApiResponse<CoreModels.ShareSessionRow> start(HttpServletRequest request,
                                                         @RequestBody StartShare body) {
        return ApiResponse.ok(teams.start((String) request.getAttribute("coreUserId"), body.cityAdcode()));
    }

    @GetMapping("/share-sessions/hall")
    public ApiResponse<List<Map<String, Object>>> hall(HttpServletRequest request,
                                                       @RequestParam String cityAdcode) {
        return ApiResponse.ok(teams.hall((String) request.getAttribute("coreUserId"), cityAdcode));
    }

    @PostMapping("/share-sessions/{id}/likes")
    public ApiResponse<Map<String, Object>> like(HttpServletRequest request,
                                                  @PathVariable String id,
                                                  @RequestBody LikeRequest body) {
        return ApiResponse.ok(teams.like((String) request.getAttribute("coreUserId"), id, body.targetUserId()));
    }
}
