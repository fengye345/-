package cn.travelog.config;

import cn.travelog.auth.AuthInterceptor;
import cn.travelog.core.CoreAuthInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final AuthInterceptor authInterceptor;
    private final CoreAuthInterceptor coreAuthInterceptor;

    public WebConfig(AuthInterceptor authInterceptor, CoreAuthInterceptor coreAuthInterceptor) {
        this.authInterceptor = authInterceptor;
        this.coreAuthInterceptor = coreAuthInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/api/v1/**")
                .excludePathPatterns("/api/v1/auth/**", "/api/v1/health");
        registry.addInterceptor(coreAuthInterceptor)
                .addPathPatterns("/api/v2/**")
                .excludePathPatterns("/api/v2/auth/login", "/api/v2/health", "/api/v2/share-links/**");
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*",
                        "capacitor://localhost", "https://localhost")
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .exposedHeaders("X-Trace-Id", "Idempotency-Key")
                .maxAge(3600);
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/photos/**")
                .addResourceLocations("classpath:/static/photos/");
    }
}
