package com.jobinsight.common.exception;

import com.jobinsight.common.api.R;
import com.jobinsight.common.api.ResultCode;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 客户端错误必须落到 40001/40401，只有真正的服务端故障才是 50001。
 */
class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void bizExceptionKeepsItsCodeAndStatus() {
        ResponseEntity<R<Object>> response =
                handler.handleBiz(new BizException(ResultCode.CONFLICT, "已存在"));

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().code()).isEqualTo(ResultCode.CONFLICT.code());
        assertThat(response.getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void tooManyRequestsKeepsHttp429() {
        ResponseEntity<R<Object>> response =
                handler.handleBiz(new BizException(ResultCode.TOO_MANY_REQUESTS, "太快了"));

        assertThat(response.getStatusCode().value()).isEqualTo(429);
        assertThat(response.getBody().code()).isEqualTo(ResultCode.TOO_MANY_REQUESTS.code());
    }

    @Test
    void methodNotSupportedIsClientErrorNot50001() {
        ResponseEntity<R<Object>> response =
                handler.handleMethodNotSupported(new HttpRequestMethodNotSupportedException("GET"));

        assertThat(response.getBody().code()).isEqualTo(ResultCode.PARAM_INVALID.code());
        assertThat(response.getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void unsupportedMediaTypeIsClientError() {
        ResponseEntity<R<Object>> response = handler.handleMediaType(
                new HttpMediaTypeNotSupportedException(MediaType.TEXT_PLAIN,
                        java.util.List.of(MediaType.APPLICATION_JSON)));

        assertThat(response.getBody().code()).isEqualTo(ResultCode.PARAM_INVALID.code());
    }

    @Test
    void unknownPathIsNotFound() {
        ResponseEntity<R<Object>> response =
                handler.handleNotFound(new NoResourceFoundException(HttpMethod.GET, "/api/nonexistent"));

        assertThat(response.getBody().code()).isEqualTo(ResultCode.NOT_FOUND.code());
    }

    @Test
    void duplicateKeyMapsToConflict() {
        ResponseEntity<R<Object>> response = handler.handleDuplicateKey(new DuplicateKeyException("uk_source"));

        assertThat(response.getBody().code()).isEqualTo(ResultCode.CONFLICT.code());
        assertThat(response.getStatusCode().value()).isEqualTo(200);
    }

    @Test
    void unexpectedExceptionIsInternalError() {
        ResponseEntity<R<Object>> response = handler.handleUnknown(new IllegalStateException("boom"));

        assertThat(response.getBody().code()).isEqualTo(ResultCode.INTERNAL_ERROR.code());
    }

    @Test
    void resultCodesAreUniqueAndHttpStatusIsContractual() {
        assertThat(java.util.Arrays.stream(ResultCode.values()).map(ResultCode::code).distinct().count())
                .isEqualTo(ResultCode.values().length);
        assertThat(ResultCode.TOO_MANY_REQUESTS.httpStatus()).isEqualTo(429);
        assertThat(ResultCode.UNAVAILABLE.httpStatus()).isEqualTo(503);
        assertThat(ResultCode.SUCCESS.code()).isZero();
    }
}
