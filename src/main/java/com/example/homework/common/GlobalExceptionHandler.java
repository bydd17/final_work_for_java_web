package com.example.homework.common;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse> handleBusiness(BusinessException e) {
        HttpStatus status = e.getCode() == 401 ? HttpStatus.UNAUTHORIZED
                : e.getCode() == 403 ? HttpStatus.FORBIDDEN
                : e.getCode() == 404 ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(ApiResponse.fail(e.getCode(), e.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse> handleValidation(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .findFirst()
                .map(err -> err.getField() + " " + err.getDefaultMessage())
                .orElse("参数校验失败");
        return ResponseEntity.badRequest().body(ApiResponse.fail(400, msg));
    }

    /**
     * 兜底异常处理。参数类异常（非法枚举、数字格式、类型不匹配、缺少参数、
     * 请求体无法解析）属于调用方错误，统一返回 400；其余才是 500。
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse> handleOther(Exception e, HttpServletRequest request) {
        if (isClientError(e)) {
            return ResponseEntity.badRequest().body(ApiResponse.fail(400, describeClientError(e)));
        }
        log.error("请求 {} 处理失败", request.getRequestURI(), e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.fail(500, "服务器内部错误：" + e.getMessage()));
    }

    private boolean isClientError(Exception e) {
        return e instanceof IllegalArgumentException
                || e instanceof MethodArgumentTypeMismatchException
                || e instanceof MissingServletRequestParameterException
                || e instanceof HttpMessageNotReadableException
                || e instanceof DataIntegrityViolationException;
    }

    private String describeClientError(Exception e) {
        if (e instanceof MethodArgumentTypeMismatchException mismatch) {
            return "参数类型不正确：" + mismatch.getName();
        }
        if (e instanceof MissingServletRequestParameterException missing) {
            return "缺少必要参数：" + missing.getParameterName();
        }
        if (e instanceof HttpMessageNotReadableException) {
            return "请求体格式不正确";
        }
        if (e instanceof DataIntegrityViolationException) {
            return "数据冲突，请检查编号等唯一字段是否重复";
        }
        String message = e.getMessage();
        if (e instanceof NumberFormatException) {
            return "参数应为数字：" + message;
        }
        return message == null || message.isBlank() ? "请求参数不合法" : "请求参数不合法：" + message;
    }
}
