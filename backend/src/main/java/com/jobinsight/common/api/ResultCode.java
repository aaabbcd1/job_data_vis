package com.jobinsight.common.api;

/**
 * 业务错误码。新增错误码必须同步设计文档 7.7 与前端 request.js 映射。
 */
public enum ResultCode {

    SUCCESS(0, "ok", 200),
    PARAM_INVALID(40001, "参数校验失败", 200),
    UNAUTHORIZED(40101, "未登录或登录已失效", 200),
    ACCOUNT_LOCKED(40102, "账号已锁定", 200),
    FORBIDDEN(40301, "无权限访问", 200),
    NOT_FOUND(40401, "资源不存在", 200),
    CONFLICT(40901, "数据已存在", 200),
    TOO_MANY_REQUESTS(42901, "请求过于频繁", 429),
    INTERNAL_ERROR(50001, "服务内部错误", 200),
    CRAWL_FAILED(50002, "采集任务失败", 200),
    UNAVAILABLE(50301, "服务暂不可用", 503);

    private final int code;
    private final String message;
    private final int httpStatus;

    ResultCode(int code, String message, int httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public int code() {
        return code;
    }

    public String message() {
        return message;
    }

    public int httpStatus() {
        return httpStatus;
    }
}
