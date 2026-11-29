package com.jobinsight.module.auth.dto;

public record TokenResp(
        String accessToken,
        String refreshToken,
        long expiresIn,
        String role,
        String nickname
) {
}
