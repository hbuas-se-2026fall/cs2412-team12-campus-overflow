package com.campusoverflow.identity.interfaces.rest.dto;

import java.time.Instant;

/**
 * 登录响应：令牌 + 过期时间 + 用户信息。
 */
public record LoginResponse(String token, Instant expiresAt, UserResponse user) {
}
