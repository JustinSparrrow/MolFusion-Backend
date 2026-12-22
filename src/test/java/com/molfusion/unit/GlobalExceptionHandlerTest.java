package com.molfusion.unit;

import com.molfusion.common.exception.BusinessException;
import com.molfusion.common.exception.GlobalExceptionHandler;
import com.molfusion.common.result.ResultVO;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@DisplayName("GlobalExceptionHandler")
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    @DisplayName("客户端已离开时不重复写入错误响应，普通服务器异常仍返回 500")
    void handlesDisconnectedClientSeparately() {
        assertNull(handler.handleSystemException(new RuntimeException(new java.io.EOFException())));
        assertEquals(500, handler.handleSystemException(new java.io.IOException("read failed")).getStatusCode().value());
    }

    @Test
    void mapsMissingResourcesAndInvalidParameters() {
        assertEquals(400, handler.invalidParameter().getStatusCode().value());
        assertEquals(404, handler.missingResource().getStatusCode().value());
    }

    @Test
    @DisplayName("业务异常与 HTTP 状态映射")
    void shouldMapBusinessAndSystemExceptions() {
        assertEquals(404, handler.handleBusinessException(new BusinessException(404, "nf")).getStatusCode().value());
        assertEquals(500, handler.handleBusinessException(new BusinessException(9999, "bad")).getStatusCode().value());
        assertEquals(400, handler.handleIllegalArgumentException(new IllegalArgumentException("x")).getStatusCode().value());
        assertEquals(500, handler.handleSystemException(new RuntimeException("x")).getStatusCode().value());
    }

    @Test
    @DisplayName("校验与请求体异常 → 400")
    void shouldHandleValidationExceptions() {
        BeanPropertyBindingResult bindingResult = new BeanPropertyBindingResult(new Object(), "target");
        bindingResult.addError(new FieldError("target", "pageNum", "invalid"));
        assertEquals(400, handler.handleMethodArgumentNotValidException(
                new MethodArgumentNotValidException(null, bindingResult)).getStatusCode().value());

        @SuppressWarnings("unchecked")
        ConstraintViolation<Object> violation = mock(ConstraintViolation.class);
        Path path = mock(Path.class);
        when(violation.getPropertyPath()).thenReturn(path);
        when(path.toString()).thenReturn("keyword");
        when(violation.getMessage()).thenReturn("empty");
        assertEquals(400, handler.handleConstraintViolationException(
                new ConstraintViolationException(Set.of(violation))).getStatusCode().value());

        ResponseEntity<ResultVO<?>> unreadable = handler.handleHttpMessageNotReadableException(
                new org.springframework.http.converter.HttpMessageNotReadableException("bad", null));
        assertEquals(400, unreadable.getStatusCode().value());
        assertEquals("请求体格式不正确", unreadable.getBody().getMessage());
    }
}
