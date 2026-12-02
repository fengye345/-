package cn.travelog.core;

import cn.travelog.common.ApiResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v2/auth")
public class CoreAuthController {
    private final CoreAuthService auth;

    public CoreAuthController(CoreAuthService auth) {
        this.auth = auth;
    }

    public record LoginRequest(@NotBlank String phone, @NotBlank String code) {}

    @PostMapping("/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody LoginRequest request) {
        return ApiResponse.ok(auth.login(request.phone(), request.code()));
    }

    @GetMapping("/me")
    public ApiResponse<Map<String, Object>> me(HttpServletRequest request) {
        return ApiResponse.ok(auth.me((String) request.getAttribute("coreUserId")));
    }

    @DeleteMapping("/session")
    public ApiResponse<Void> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) auth.logout(header.substring(7).trim());
        return ApiResponse.ok();
    }
}
