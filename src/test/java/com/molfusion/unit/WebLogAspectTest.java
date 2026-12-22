package com.molfusion.unit;

import com.molfusion.common.aop.WebLogAspect;
import com.molfusion.common.exception.BusinessException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * WebLogAspect 单元测试 — 覆盖成功/失败、IP 解析等分支。
 */
@DisplayName("WebLogAspect 单元测试")
class WebLogAspectTest {

    private final WebLogAspect webLogAspect = new WebLogAspect();

    @Test
    @DisplayName("无 RequestContext 时仍正常 proceed")
    void shouldProceedWithoutRequestContext() throws Throwable {
        RequestContextHolder.resetRequestAttributes();
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        Signature signature = mock(Signature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getName()).thenReturn("testMethod");
        when(joinPoint.proceed()).thenReturn("done");

        assertEquals("done", webLogAspect.doAround(joinPoint));
    }

    @Test
    @DisplayName("成功请求记录日志并返回结果")
    void shouldLogSuccessfulRequest() throws Throwable {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/search/fuzzy");
        request.addHeader("X-Forwarded-For", "203.0.113.10, 70.41.3.18");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        Signature signature = mock(Signature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getName()).thenReturn("fuzzySearch");
        when(joinPoint.proceed()).thenReturn("ok");

        assertEquals("ok", webLogAspect.doAround(joinPoint));
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    @DisplayName("请求失败时记录 warn 并重新抛出")
    void shouldLogAndRethrowOnFailure() throws Throwable {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/search/fuzzy");
        request.addHeader("X-Real-IP", "10.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        Signature signature = mock(Signature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getName()).thenReturn("fuzzySearch");
        when(joinPoint.proceed()).thenThrow(new BusinessException(400, "bad"));

        assertThrows(BusinessException.class, () -> webLogAspect.doAround(joinPoint));
        RequestContextHolder.resetRequestAttributes();
    }
}
