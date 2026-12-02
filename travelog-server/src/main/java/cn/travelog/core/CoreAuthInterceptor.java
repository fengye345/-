package cn.travelog.core;

import cn.travelog.common.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

@Component
public class CoreAuthInterceptor implements HandlerInterceptor {
    private static final Set<String> PUBLIC = Set.of(
            "/api/v2/auth/login", "/api/v2/health", "/api/v2/share-links/");

    private final CoreSessionStore sessions;
    private final CoreRepository repo;

    public CoreAuthInterceptor(CoreSessionStore sessions, CoreRepository repo) {
        this.sessions = sessions;
        this.repo = repo;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;
        String path = request.getRequestURI();
        if (PUBLIC.stream().anyMatch(path::startsWith)) return true;

        String token = request.getHeader("X-Session-Token");
        String header = request.getHeader("Authorization");
        if (token == null && header != null && header.startsWith("Bearer ")) {
            token = header.substring(7).trim();
        }
        if (token == null || token.isBlank()) {
            throw ApiException.unauthorized("请先登录");
        }
        String userId = sessions.userId(token)
                .orElseThrow(() -> ApiException.unauthorized("登录已失效，请重新登录"));
        if (repo.userById(userId).isEmpty()) {
            throw ApiException.unauthorized("账号不可用");
        }
        request.setAttribute("coreUserId", userId);
        request.setAttribute("coreToken", token);
        return true;
    }
}
