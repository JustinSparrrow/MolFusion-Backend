package com.molfusion.common.aop;

import com.molfusion.common.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import org.springframework.data.redis.core.script.DefaultRedisScript;

@Slf4j
@Aspect
@Order(20)
@Component
@RequiredArgsConstructor
public class RateLimitAspect {

    // Increment and expiry share one Redis operation. Repair legacy keys without a TTL.
    private static final DefaultRedisScript<Long> WINDOW = new DefaultRedisScript<>("""
            local hits = redis.call('INCR', KEYS[1])
            if hits == 1 or redis.call('TTL', KEYS[1]) < 0 then
                redis.call('EXPIRE', KEYS[1], ARGV[1])
            end
            return hits
            """, Long.class);

    private final RedisTemplate<String, Object> redisTemplate;

    @Value("${app.rate-limit.enabled:true}")
    private boolean enabled;

    @Value("${app.rate-limit.window-seconds:60}")
    private long windowSeconds;

    @Value("${app.rate-limit.max-requests:120}")
    private long maxRequests;

    @Value("${app.rate-limit.search-max-requests:120}")
    private long searchMaxRequests;

    @Value("${app.rate-limit.export-max-requests:20}")
    private long exportMaxRequests;

    @Value("${app.rate-limit.model-max-requests:30}")
    private long modelMaxRequests;

    @Around("com.molfusion.common.aop.WebLogAspect.controllerPointcut()")
    public Object limit(ProceedingJoinPoint joinPoint) throws Throwable {
        if (!enabled) {
            return joinPoint.proceed();
        }

        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return joinPoint.proceed();
        }

        HttpServletRequest request = attributes.getRequest();
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return joinPoint.proceed();
        }

        String requestUri = WebLogAspect.route(request);
        long requestLimit = limitFor(requestUri);
        String key = "rate_limit:" + request.getRemoteAddr() + ":" + request.getMethod() + ":" + requestUri;

        try {
            Long count = redisTemplate.execute(WINDOW, List.of(key), Math.toIntExact(windowSeconds));
            if (count == null) throw new IllegalStateException("Missing Redis counter");
            if (count > requestLimit) {
                throw new BusinessException(429, "请求过于频繁，请稍后再试");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("Redis 限流检查失败，拒绝请求: {}", e.getClass().getSimpleName());
            throw new BusinessException(503, "服务暂不可用，请稍后再试");
        }

        return joinPoint.proceed();
    }

    private long limitFor(String requestUri) {
        if (requestUri.startsWith("/api/export")) {
            return exportMaxRequests;
        }
        if (requestUri.endsWith("/3d-model")) {
            return modelMaxRequests;
        }
        if (requestUri.startsWith("/api/search")) {
            return searchMaxRequests;
        }
        return maxRequests;
    }
}
