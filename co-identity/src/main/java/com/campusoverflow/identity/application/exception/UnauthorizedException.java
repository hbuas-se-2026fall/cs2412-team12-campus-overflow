package com.campusoverflow.identity.application.exception;

import com.campusoverflow.shared.domain.DomainException;

/**
 * 未认证（{@code AUTH_UNAUTHORIZED}）：缺少、过期或签名不合法的访问令牌。
 */
public class UnauthorizedException extends DomainException {

    private static final long serialVersionUID = 1L;

    public static final String CODE = "AUTH_UNAUTHORIZED";

    public UnauthorizedException() {
        super(CODE, "请先登录");
    }

    public UnauthorizedException(String message) {
        super(CODE, message);
    }
}
