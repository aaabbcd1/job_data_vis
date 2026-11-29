package com.jobinsight.common.api;

import org.slf4j.MDC;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 统一响应体。code=0 成功，非 0 为业务错误。
 */
public record R<T>(int code, String message, T data, String timestamp, String traceId) {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public static <T> R<T> ok(T data) {
        return new R<>(ResultCode.SUCCESS.code(), ResultCode.SUCCESS.message(), data, now(), currentTraceId());
    }

    public static <T> R<T> ok() {
        return ok(null);
    }

    public static <T> R<T> fail(ResultCode resultCode) {
        return fail(resultCode, resultCode.message(), null);
    }

    public static <T> R<T> fail(ResultCode resultCode, String message) {
        return fail(resultCode, message, null);
    }

    public static <T> R<T> fail(ResultCode resultCode, String message, T data) {
        return new R<>(resultCode.code(), message, data, now(), currentTraceId());
    }

    private static String now() {
        return LocalDateTime.now().format(FORMATTER);
    }

    private static String currentTraceId() {
        String value = MDC.get("traceId");
        return value == null ? "" : value;
    }
}
