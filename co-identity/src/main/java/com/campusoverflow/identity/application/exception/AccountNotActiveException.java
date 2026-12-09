package com.campusoverflow.identity.application.exception;

import com.campusoverflow.identity.domain.model.UserStatus;
import com.campusoverflow.shared.domain.DomainException;

/**
 * 账号不可登录（{@code AUTH_ACCOUNT_NOT_ACTIVE}）：邮箱未验证（pending）或已被禁用（disabled）。
 *
 * <p>与"密码错误"区分开：这里说明账号本身的状态问题，方便前端提示"请先验证邮箱"。</p>
 */
public class AccountNotActiveException extends DomainException {

    private static final long serialVersionUID = 1L;

    public static final String CODE = "AUTH_ACCOUNT_NOT_ACTIVE";

    public AccountNotActiveException(UserStatus status) {
        super(CODE, status == UserStatus.PENDING
                ? "邮箱尚未验证，请先完成验证再登录"
                : "账号已被禁用，请联系管理员");
    }
}
