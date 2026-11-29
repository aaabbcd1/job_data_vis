package com.jobinsight.module.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshReq(@NotBlank(message = "refreshToken 不能为空") String refreshToken) {
}
