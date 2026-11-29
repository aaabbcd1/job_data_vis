package com.jobinsight.common.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobinsight.common.api.R;
import com.jobinsight.common.api.ResultCode;
import com.jobinsight.security.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Redis 固定窗口限流：只读 100/分钟/IP，写 20/分钟/用户，登录 10/分钟/IP，导出 5/分钟全局。
 * Redis 不可用时放行（降级优先保证可用性）。
 */
@Component
public class RateLimitInterceptor implements HandlerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(RateLimitInterceptor.class);
    private static final DateTimeFormatter WINDOW = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    private static final DefaultRedisScript<Long> SCRIPT = new DefaultRedisScript<>(
            "local current = redis.call('INCR', KEYS[1]) "
                    + "if current == 1 then redis.call('EXPIRE', KEYS[1], ARGV[2]) end "
                    + "return current > tonumber(ARGV[1]) and 1 or 0", Long.class);

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final boolean enabled;

    public RateLimitInterceptor(StringRedisTemplate redis, ObjectMapper objectMapper,
                                @Value("${jobinsight.rate-limit.enabled:true}") boolean enabled) {
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.enabled = enabled;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
                             Object handler) throws Exception {
        if (!enabled) {
            return true;
        }
        String path = request.getRequestURI();
        String ip = clientIp(request);
        String dimension;
        int limit;
        if (path.startsWith("/api/auth/login")) {
            dimension = "login:" + ip;
            limit = 10;
        } else if (path.endsWith("/jobs/export")) {
            dimension = "export:global";
            limit = 5;
        } else if ("GET".equalsIgnoreCase(request.getMethod())) {
            dimension = "ro:" + ip;
            limit = 100;
        } else {
            dimension = "rw:" + currentUserId(ip);
            limit = 20;
        }

        String key = "rate:" + dimension + ":" + LocalDateTime.now().format(WINDOW);
        try {
            Long blocked = redis.execute(SCRIPT, List.of(key), String.valueOf(limit), "60");
            if (blocked != null && blocked == 1L) {
                writeTooMany(response);
                return false;
            }
        } catch (Exception ex) {
            log.warn("限流检查失败，放行请求 path={} error={}", path, ex.getMessage());
        }
        return true;
    }

    private void writeTooMany(HttpServletResponse response) throws Exception {
        int retryAfter = 60 - LocalDateTime.now().getSecond();
        response.setStatus(429);
        response.setHeader("Retry-After", String.valueOf(retryAfter));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), R.fail(ResultCode.TOO_MANY_REQUESTS));
    }

    private String currentUserId(String fallback) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof LoginUser user) {
            return String.valueOf(user.id());
        }
        return fallback;
    }

    private String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
