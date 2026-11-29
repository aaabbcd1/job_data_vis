package com.jobinsight.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 签发与校验。access 与 refresh 通过 type 声明区分，防止 refresh 被当访问令牌使用。
 */
@Component
public class JwtTokenProvider {

    private final SecretKey key;
    private final long accessTtlSeconds;
    private final long refreshTtlSeconds;

    public JwtTokenProvider(
            @Value("${jobinsight.jwt.secret}") String secret,
            @Value("${jobinsight.jwt.access-ttl-seconds}") long accessTtlSeconds,
            @Value("${jobinsight.jwt.refresh-ttl-seconds}") long refreshTtlSeconds) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTtlSeconds = accessTtlSeconds;
        this.refreshTtlSeconds = refreshTtlSeconds;
    }

    public String createAccessToken(Long userId, String username, String role) {
        return build(userId, username, role, "access", accessTtlSeconds).compact();
    }

    public String createRefreshToken(Long userId, String username, String role) {
        return build(userId, username, role, "refresh", refreshTtlSeconds).compact();
    }

    private io.jsonwebtoken.JwtBuilder build(Long userId, String username, String role,
                                             String type, long ttlSeconds) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("username", username)
                .claim("role", role)
                .claim("type", type)
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSeconds)))
                .signWith(key);
    }

    public Claims parse(String token) throws JwtException {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public Claims parseAccess(String token) throws JwtException {
        Claims claims = parse(token);
        if (!"access".equals(claims.get("type", String.class))) {
            throw new JwtException("非访问令牌");
        }
        return claims;
    }

    public Claims parseRefresh(String token) throws JwtException {
        Claims claims = parse(token);
        if (!"refresh".equals(claims.get("type", String.class))) {
            throw new JwtException("非刷新令牌");
        }
        return claims;
    }

    public long accessTtlSeconds() {
        return accessTtlSeconds;
    }
}
