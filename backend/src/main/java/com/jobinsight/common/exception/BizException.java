package com.jobinsight.common.exception;

import com.jobinsight.common.api.ResultCode;

/**
 * 业务异常。禁止在业务代码中抛 RuntimeException("...")。
 */
public class BizException extends RuntimeException {

    private final ResultCode resultCode;
    private final transient Object payload;

    public BizException(ResultCode resultCode) {
        this(resultCode, resultCode.message(), null);
    }

    public BizException(ResultCode resultCode, String message) {
        this(resultCode, message, null);
    }

    public BizException(ResultCode resultCode, String message, Object payload) {
        super(message);
        this.resultCode = resultCode;
        this.payload = payload;
    }

    public ResultCode getResultCode() {
        return resultCode;
    }

    public Object getPayload() {
        return payload;
    }
}
