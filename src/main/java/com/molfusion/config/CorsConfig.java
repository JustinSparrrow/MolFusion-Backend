package com.molfusion.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.CorsRegistration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Configuration
public class CorsConfig {

    private static final String[] ALLOWED_METHODS = {"GET", "POST", "OPTIONS"};
    private static final String[] ALLOWED_HEADERS = {"Content-Type", "Accept", "Origin", "X-Requested-With"};
    private static final long MAX_AGE_SECONDS = 3600L;

    private final List<String> allowedOrigins;
    private final List<String> allowedOriginPatterns;
    private final boolean allowNullOrigin;

    public CorsConfig(@Value("${app.cors.allowed-origins}") String allowedOrigins,
                      @Value("${app.cors.allowed-origin-patterns:}") String allowedOriginPatterns,
                      @Value("${app.cors.allow-null-origin:false}") boolean allowNullOrigin) {
        this.allowedOrigins = parseList(allowedOrigins);
        this.allowedOriginPatterns = parseList(allowedOriginPatterns);
        this.allowNullOrigin = allowNullOrigin;
        if (this.allowedOrigins.contains("*") || this.allowedOriginPatterns.contains("*")) {
            throw new IllegalStateException("生产安全要求不允许 CORS 来源配置为 *");
        }
    }

    private static List<String> parseList(String value) {
        if (value == null) {
            return List.of();
        }
        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .toList();
    }

    /**
     * 本地联调页可能从任意端口的 localhost / 127.0.0.1 打开；
     * file:// 直接打开时浏览器发送的 Origin 为字面量 "null"。
     * 这两类来源只在 dev profile 中开启，生产环境保持严格白名单。
     */
    private String[] effectiveAllowedOrigins() {
        List<String> origins = new ArrayList<>(allowedOrigins);
        if (allowNullOrigin && !origins.contains("null")) {
            origins.add("null");
        }
        return origins.toArray(String[]::new);
    }

    private String[] effectiveAllowedOriginPatterns() {
        return allowedOriginPatterns.toArray(String[]::new);
    }

    private CorsRegistration applyCommon(CorsRegistration registration) {
        return registration
                .allowedOrigins(effectiveAllowedOrigins())
                .allowedOriginPatterns(effectiveAllowedOriginPatterns())
                .allowedMethods(ALLOWED_METHODS)
                .allowedHeaders(ALLOWED_HEADERS)
                .maxAge(MAX_AGE_SECONDS);
    }

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                applyCommon(registry.addMapping("/api/**"));
                applyCommon(registry.addMapping("/actuator/health"));
                applyCommon(registry.addMapping("/media/**"));
            }
        };
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(effectiveAllowedOrigins()));
        configuration.setAllowedOriginPatterns(List.of(effectiveAllowedOriginPatterns()));
        configuration.setAllowedMethods(List.of(ALLOWED_METHODS));
        configuration.setAllowedHeaders(List.of(ALLOWED_HEADERS));
        configuration.setMaxAge(MAX_AGE_SECONDS);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", configuration);
        source.registerCorsConfiguration("/actuator/health", configuration);
        source.registerCorsConfiguration("/media/**", configuration);
        return source;
    }
}
