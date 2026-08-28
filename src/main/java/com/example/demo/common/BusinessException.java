package com.example.demo.common;

import org.springframework.http.HttpStatus;

/**
 * 业务异常，例如「用户名已存在」。
 * 抛出后由 GlobalExceptionHandler 转成对应 HTTP 状态码和 JSON，Controller 里就不用写一堆 if。
 */
public class BusinessException extends RuntimeException {

    private final HttpStatus status;

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
