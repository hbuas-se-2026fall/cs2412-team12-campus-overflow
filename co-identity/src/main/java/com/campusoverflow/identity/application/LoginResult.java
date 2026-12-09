package com.campusoverflow.identity.application;

import com.campusoverflow.identity.domain.model.User;
import com.campusoverflow.shared.identity.UserId;

import java.time.Instant;

/**
 * 登录结果：访问令牌 + 过期时间 + 用户快照。
 *
 * @param token      JWT（HS256），前端放在 {@code Authorization: Bearer <token>}
 * @param expiresAt  过期时间（UTC）
 * @param user       登录成功的用户聚合
 */
public record LoginResult(String token, Instant expiresAt, User user) {

    public UserId userId() {
        return user.id();
    }
}
