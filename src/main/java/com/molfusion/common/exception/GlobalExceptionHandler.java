package com.molfusion.common.exception;

import com.molfusion.common.result.ResultVO;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.util.DisconnectedClientHelper;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    // 拦截我们自定义的业务异常 (比如：最小值大于最大值)
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ResultVO<?>> handleBusinessException(BusinessException e) {
        log.warn("业务异常: {}", e.getMessage());
        return error(e.getCode(), e.getMessage());
    }

    // 拦截参数异常 (比如：批量查询时传入空列表)
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ResultVO<?>> handleIllegalArgumentException(IllegalArgumentException e) {
        log.warn("参数异常: {}", e.getMessage());
        return error(400, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ResultVO<?>> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.warn("请求体参数校验失败: {}", message);
        return error(400, message);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ResultVO<?>> handleConstraintViolationException(ConstraintViolationException e) {
        String message = e.getConstraintViolations().stream()
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining("; "));
        log.warn("请求参数校验失败: {}", message);
        return error(400, message);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ResultVO<?>> handleHttpMessageNotReadableException(HttpMessageNotReadableException e) {
        log.warn("请求体解析失败: {}", e.getMessage());
        return error(400, "请求体格式不正确");
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ResultVO<?>> invalidParameter() {
        return error(400, "缺少必要参数或参数类型不正确");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ResultVO<?>> missingResource() {
        return error(404, "请求的资源不存在");
    }

    // 拦截系统兜底异常
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ResultVO<?>> handleSystemException(Exception e) {
        // Navigating away can cancel a response during JSON serialization.
        // There is no client left to receive a second error body.
        if (DisconnectedClientHelper.isClientDisconnectedException(e)) {
            log.debug("客户端已断开连接，停止写入响应");
            return null;
        }
        log.error("系统内部异常", e);
        return error(500, "服务器开小差了，请稍后重试");
    }

    private ResponseEntity<ResultVO<?>> error(Integer code, String message) {
        int httpStatus = (code != null && code >= 100 && code <= 599) ? code : 500;
        return ResponseEntity.status(HttpStatusCode.valueOf(httpStatus))
                .body(ResultVO.error(code, message));
    }
}
