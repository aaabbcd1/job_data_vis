package com.jobinsight.common.exception;

import com.jobinsight.common.api.R;
import com.jobinsight.common.api.ResultCode;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

/**
 * 全局异常出口：业务异常返回业务码，客户端错误返回 40001/40401，未知异常返回 50001 并记录 traceId。
 * 只有真正的服务端故障才应落到 50001，避免把 405/415/未知路径当作内部错误。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BizException.class)
    public ResponseEntity<R<Object>> handleBiz(BizException ex) {
        return ResponseEntity.status(ex.getResultCode().httpStatus())
                .body(R.fail(ex.getResultCode(), ex.getMessage(), ex.getPayload()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<R<Object>> handleInvalid(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(this::describe)
                .collect(Collectors.joining("; "));
        return ResponseEntity.ok(R.fail(ResultCode.PARAM_INVALID, message));
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<R<Object>> handleBind(BindException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(this::describe)
                .collect(Collectors.joining("; "));
        return ResponseEntity.ok(R.fail(ResultCode.PARAM_INVALID, message));
    }

    /** 方法参数上的 @Validated 校验失败，返回具体字段，供前端标红。 */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<R<Object>> handleConstraint(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(this::describe)
                .collect(Collectors.joining("; "));
        return ResponseEntity.ok(R.fail(ResultCode.PARAM_INVALID,
                message.isEmpty() ? "请求参数格式不正确" : message));
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<R<Object>> handleBadRequest(Exception ex) {
        return ResponseEntity.ok(R.fail(ResultCode.PARAM_INVALID, "请求参数格式不正确"));
    }

    /** 请求方法与映射不符（如对 POST 接口发 GET）：属于客户端错误，不应记为 50001。 */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<R<Object>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.ok(R.fail(ResultCode.PARAM_INVALID,
                "请求方法不支持: " + ex.getMethod()));
    }

    /** Content-Type 不匹配，例如向 JSON 接口提交 text/plain。 */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<R<Object>> handleMediaType(HttpMediaTypeNotSupportedException ex) {
        return ResponseEntity.ok(R.fail(ResultCode.PARAM_INVALID, "请求 Content-Type 不支持"));
    }

    /** 路径不存在（Spring 6.1 静态资源兜底与显式 404）。 */
    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<R<Object>> handleNotFound(Exception ex) {
        return ResponseEntity.ok(R.fail(ResultCode.NOT_FOUND));
    }

    /** 唯一键冲突（并发重复写入），按契约返回 40901 而不是 50001。 */
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<R<Object>> handleDuplicateKey(DuplicateKeyException ex) {
        log.warn("唯一键冲突: {}", ex.getMostSpecificCause().getMessage());
        return ResponseEntity.ok(R.fail(ResultCode.CONFLICT, "数据已存在"));
    }

    @ExceptionHandler(org.springframework.security.access.AccessDeniedException.class)
    public ResponseEntity<R<Object>> handleDenied(
            org.springframework.security.access.AccessDeniedException ex) {
        return ResponseEntity.ok(R.fail(ResultCode.FORBIDDEN));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<R<Object>> handleUnknown(Exception ex) {
        log.error("未处理异常: {}", ex.getMessage(), ex);
        return ResponseEntity.ok(R.fail(ResultCode.INTERNAL_ERROR));
    }

    private String describe(FieldError error) {
        return error.getField() + ": " + error.getDefaultMessage();
    }

    private String describe(ConstraintViolation<?> violation) {
        String path = violation.getPropertyPath() == null ? "" : violation.getPropertyPath().toString();
        int dot = path.lastIndexOf('.');
        return (dot >= 0 ? path.substring(dot + 1) : path) + ": " + violation.getMessage();
    }
}
