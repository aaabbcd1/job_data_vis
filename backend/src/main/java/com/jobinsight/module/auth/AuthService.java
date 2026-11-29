package com.jobinsight.module.auth;

import com.jobinsight.common.api.ResultCode;
import com.jobinsight.common.exception.BizException;
import com.jobinsight.module.auth.dto.LoginReq;
import com.jobinsight.module.auth.dto.TokenResp;
import com.jobinsight.module.auth.entity.UserEntity;
import com.jobinsight.module.auth.mapper.UserMapper;
import com.jobinsight.module.system.mapper.OperationLogMapper;
import com.jobinsight.security.JwtTokenProvider;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 登录：账号锁定、失败计数、令牌签发。
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final OperationLogMapper operationLogMapper;
    private final int maxFailCount;
    private final int lockMinutes;

    public AuthService(UserMapper userMapper,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider tokenProvider,
                       OperationLogMapper operationLogMapper,
                       @Value("${jobinsight.login.max-fail-count}") int maxFailCount,
                       @Value("${jobinsight.login.lock-minutes}") int lockMinutes) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.operationLogMapper = operationLogMapper;
        this.maxFailCount = maxFailCount;
        this.lockMinutes = lockMinutes;
    }

    public TokenResp login(LoginReq req, String ip) {
        long start = System.currentTimeMillis();
        UserEntity user = userMapper.findByUsername(req.username());
        if (user == null) {
            audit(req.username(), ip, "LOGIN", "FAILED", "用户不存在", start);
            throw new BizException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (user.getLockUntil() != null && user.getLockUntil().isAfter(LocalDateTime.now())) {
            long remain = Duration.between(LocalDateTime.now(), user.getLockUntil()).toSeconds();
            throw new BizException(ResultCode.ACCOUNT_LOCKED, "账号已锁定，请稍后再试",
                    Map.of("remainSeconds", Math.max(remain, 0)));
        }
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new BizException(ResultCode.FORBIDDEN, "账号已停用");
        }
        if (!passwordEncoder.matches(req.password(), user.getPassword())) {
            userMapper.incrementFail(user.getId());
            int failCount = (user.getFailCount() == null ? 0 : user.getFailCount()) + 1;
            if (failCount >= maxFailCount) {
                userMapper.lock(user.getId(), LocalDateTime.now().plusMinutes(lockMinutes));
                log.warn("账号 {} 连续失败 {} 次，锁定 {} 分钟", user.getUsername(), failCount, lockMinutes);
            }
            audit(req.username(), ip, "LOGIN", "FAILED", "密码错误", start);
            throw new BizException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }

        userMapper.markLoginSuccess(user.getId());
        String access = tokenProvider.createAccessToken(user.getId(), user.getUsername(), user.getRoleCode());
        String refresh = tokenProvider.createRefreshToken(user.getId(), user.getUsername(), user.getRoleCode());
        audit(user.getUsername(), ip, "LOGIN", "SUCCESS", null, start);
        return new TokenResp(access, refresh, tokenProvider.accessTtlSeconds(),
                user.getRoleCode(), user.getNickname());
    }

    public TokenResp refresh(String refreshToken) {
        Claims claims;
        try {
            claims = tokenProvider.parseRefresh(refreshToken);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BizException(ResultCode.UNAUTHORIZED, "刷新令牌无效，请重新登录");
        }
        Long userId = Long.valueOf(claims.getSubject());
        UserEntity user = userMapper.findById(userId);
        if (user == null || user.getStatus() == null || user.getStatus() == 0) {
            throw new BizException(ResultCode.UNAUTHORIZED, "账号不可用");
        }
        String access = tokenProvider.createAccessToken(user.getId(), user.getUsername(), user.getRoleCode());
        return new TokenResp(access, refreshToken, tokenProvider.accessTtlSeconds(),
                user.getRoleCode(), user.getNickname());
    }

    private void audit(String operator, String ip, String action, String result,
                       String error, long start) {
        try {
            operationLogMapper.insert(MDC.get("traceId"), operator, ip == null ? "unknown" : ip,
                    action, null, null, result, error, (int) (System.currentTimeMillis() - start));
        } catch (Exception ex) {
            // 审计失败不影响主流程，但必须留日志
            log.warn("审计日志写入失败 operator={} action={} error={}", operator, action, ex.getMessage());
        }
    }
}
