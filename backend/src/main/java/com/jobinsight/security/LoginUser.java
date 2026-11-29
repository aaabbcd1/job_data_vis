package com.jobinsight.security;

/**
 * 登录态主体，仅存放鉴权必需字段。
 */
public record LoginUser(Long id, String username, String role) {
}
