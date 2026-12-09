package com.campusoverflow.identity.application.exception;

import com.campusoverflow.shared.domain.DomainException;

/**
 * 登录失败（{@code AUTH_INVALID_CREDENTIALS}）：邮箱不存在或密码不匹配。
 *
 * <p>两种情况共用同一个错误码与文案，避免泄露"这个邮箱是否注册过"。</p>
 */
public class InvalidCredentialsException extends DomainException {

    private static final long serialVersionUID = 1L;

    public static final String CODE = "AUTH_INVALID_CREDENTIALS";

    public InvalidCredentialsException() {
        super(CODE, "邮箱或密码不正确");
    }
}
