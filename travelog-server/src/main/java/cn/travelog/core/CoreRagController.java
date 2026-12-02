package cn.travelog.core;

import cn.travelog.common.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v2/ai")
public class CoreRagController {
    private final CoreRagService rag;

    public CoreRagController(CoreRagService rag) {
        this.rag = rag;
    }

    public record ChatRequest(@NotBlank String cityAdcode, @NotBlank String question) {}

    @PostMapping("/chat")
    public ApiResponse<Map<String, Object>> chat(HttpServletRequest request,
                                                 @RequestBody ChatRequest body) {
        return ApiResponse.ok(rag.ask((String) request.getAttribute("coreUserId"),
                body.cityAdcode(), body.question()));
    }
}
