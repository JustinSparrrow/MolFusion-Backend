package com.molfusion.unit;

import com.molfusion.common.aop.RateLimitAspect;
import com.molfusion.common.exception.BusinessException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import java.util.List;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimitAspectTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;
    @InjectMocks
    private RateLimitAspect rateLimitAspect;

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(rateLimitAspect, "enabled", true);
        ReflectionTestUtils.setField(rateLimitAspect, "windowSeconds", 60L);
        ReflectionTestUtils.setField(rateLimitAspect, "exportMaxRequests", 1L);
        ReflectionTestUtils.setField(rateLimitAspect, "maxRequests", 3L);
        ReflectionTestUtils.setField(rateLimitAspect, "modelMaxRequests", 2L);
    }

    @AfterEach
    void resetRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void bypassesPreflightAndNonHttpCalls() throws Throwable {
        var call = mock(ProceedingJoinPoint.class);
        when(call.proceed()).thenReturn("ok");
        assertEquals("ok", rateLimitAspect.limit(call));
        var request = new MockHttpServletRequest("OPTIONS", "/api/search/fuzzy");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        assertEquals("ok", rateLimitAspect.limit(call));
        verifyNoInteractions(redisTemplate);
    }

    @ParameterizedTest
    @CsvSource({"/api/visualization/molecule/1/3d-model, 2, '192.0.2.1, 192.0.2.2'",
            "/api/visualization/dashboard/stats, 3, ' '"})
    void perRouteWindowAndClientKey(String uri, long limit, String forwarded) throws Throwable {
        var request = new MockHttpServletRequest("GET", uri);
        request.setRemoteAddr("127.0.0.1");
        String pattern = uri.replace("/1/", "/{id}/");
        request.setAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE, pattern);
        request.addHeader("X-Forwarded-For", forwarded);
        request.addHeader("X-Real-IP", "192.0.2.3");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        var call = mock(ProceedingJoinPoint.class);
        when(call.proceed()).thenReturn("ok");
        String key = "rate_limit:127.0.0.1:GET:" + pattern;
        when(redisTemplate.execute(org.mockito.ArgumentMatchers.<RedisScript<Long>>any(), eq(List.of(key)), eq(60))).thenReturn(1L, limit, limit + 1);
        assertEquals("ok", rateLimitAspect.limit(call));
        assertEquals("ok", rateLimitAspect.limit(call));
        assertEquals(429, assertThrows(BusinessException.class, () -> rateLimitAspect.limit(call)).getCode());
        verify(redisTemplate, org.mockito.Mockito.times(3)).execute(org.mockito.ArgumentMatchers.<RedisScript<Long>>any(), eq(List.of(key)), eq(60));
    }

    @Test
    void skipsWhenDisabled() throws Throwable {
        ReflectionTestUtils.setField(rateLimitAspect, "enabled", false);
        ProceedingJoinPoint jp = mock(ProceedingJoinPoint.class);
        when(jp.proceed()).thenReturn("ok");
        assertEquals("ok", rateLimitAspect.limit(jp));
    }

    @Test
    void returns429WhenOverLimit() {
        when(redisTemplate.execute(org.mockito.ArgumentMatchers.<RedisScript<Long>>any(), anyList(), eq(60))).thenReturn(2L);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/export/prepare");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        assertEquals(429, assertThrows(BusinessException.class,
                () -> rateLimitAspect.limit(mock(ProceedingJoinPoint.class))).getCode());
    }

    @Test
    void failClosedWhenRedisDown() {
        when(redisTemplate.execute(org.mockito.ArgumentMatchers.<RedisScript<Long>>any(), anyList(), eq(60))).thenThrow(new RuntimeException("down"));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/search/fuzzy");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        BusinessException ex = assertThrows(BusinessException.class,
                () -> rateLimitAspect.limit(mock(ProceedingJoinPoint.class)));
        assertEquals(503, ex.getCode());
    }
}
