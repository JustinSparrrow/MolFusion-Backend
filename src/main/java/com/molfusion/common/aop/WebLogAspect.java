package com.molfusion.common.aop;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerMapping;
import java.util.concurrent.TimeUnit;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Slf4j
@Aspect
@Order(10)
@Component
public class WebLogAspect {

    // Only project REST controllers; includes feature packages such as benchmark.
    @Pointcut("within(com.molfusion..*) && @within(org.springframework.web.bind.annotation.RestController)")
    public void controllerPointcut() {}

    @Around("controllerPointcut()")
    public Object doAround(ProceedingJoinPoint joinPoint) throws Throwable {
        long startTime = System.nanoTime();
        String methodName = joinPoint.getSignature().getName();
        HttpServletRequest request = currentRequest();
        String httpMethod = request != null ? request.getMethod() : "N/A";
        String uri = request != null ? route(request) : "N/A";
        String clientIp = request != null ? request.getRemoteAddr() : "N/A";

        log.info("收到请求: method={}, uri={}, handler={}, clientIp={}", httpMethod, uri, methodName, clientIp);

        try {
            // 执行真正的业务逻辑
            Object result = joinPoint.proceed();
            long timeCost = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);
            log.info("控制器返回: method={}, uri={}, handler={}, status=returned, cost={}ms", httpMethod, uri, methodName, timeCost);
            return result;
        } catch (Throwable e) {
            long timeCost = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startTime);
            log.warn("请求失败: method={}, uri={}, handler={}, status=failed, cost={}ms, error={}",
                    httpMethod, uri, methodName, timeCost, e.getClass().getSimpleName());
            throw e;
        }
    }

    static String route(HttpServletRequest request) {
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        return pattern == null ? request.getRequestURI() : pattern.toString();
    }

    private HttpServletRequest currentRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes != null ? attributes.getRequest() : null;
    }
}
