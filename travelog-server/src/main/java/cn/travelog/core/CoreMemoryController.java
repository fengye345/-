package cn.travelog.core;

import cn.travelog.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v2")
public class CoreMemoryController {
    private final CoreMemoryService memory;

    public CoreMemoryController(CoreMemoryService memory) {
        this.memory = memory;
    }

    public record CreateBox(@NotBlank String cityAdcode, String title) {}
    public record ShareRequest(Integer ttlHours) {}

    @GetMapping("/memory-boxes")
    public ApiResponse<List<CoreModels.BoxRow>> list(HttpServletRequest request) {
        return ApiResponse.ok(memory.list((String) request.getAttribute("coreUserId")));
    }

    @PostMapping("/memory-boxes")
    public ApiResponse<CoreModels.BoxRow> create(HttpServletRequest request,
                                                  @RequestBody CreateBox body) {
        return ApiResponse.ok(memory.create((String) request.getAttribute("coreUserId"),
                body.cityAdcode(), body.title()));
    }

    @PostMapping("/memory-boxes/{id}/share-links")
    public ApiResponse<Map<String, Object>> share(HttpServletRequest request,
                                                   @PathVariable String id,
                                                   @RequestBody(required = false) ShareRequest body) {
        return ApiResponse.ok(memory.share((String) request.getAttribute("coreUserId"), id,
                body == null ? null : body.ttlHours()));
    }

    @DeleteMapping("/memory-boxes/{id}/share-links")
    public ApiResponse<Void> revoke(HttpServletRequest request, @PathVariable String id) {
        memory.revoke((String) request.getAttribute("coreUserId"), id);
        return ApiResponse.ok();
    }

    @GetMapping("/share-links/{token}")
    public ApiResponse<Map<String, Object>> publicShare(@PathVariable String token) {
        return ApiResponse.ok(memory.publicShare(token));
    }
}
