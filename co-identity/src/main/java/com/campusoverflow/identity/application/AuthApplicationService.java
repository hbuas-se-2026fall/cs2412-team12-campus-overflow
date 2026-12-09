package com.campusoverflow.identity.application;

import com.campusoverflow.identity.application.exception.AccountNotActiveException;
import com.campusoverflow.identity.application.exception.InvalidCredentialsException;
import com.campusoverflow.identity.application.exception.UnauthorizedException;
import com.campusoverflow.identity.domain.model.Email;
import com.campusoverflow.identity.domain.model.User;
import com.campusoverflow.identity.domain.model.UserStatus;
import com.campusoverflow.identity.domain.repository.UserRepository;
import com.campusoverflow.identity.domain.service.PasswordEncoder;
import com.campusoverflow.shared.domain.EntityNotFoundException;
import com.campusoverflow.shared.identity.UserId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 认证应用服务（US-02）：登录签发令牌、按令牌取当前用户。
 *
 * <p>规则：</p>
 * <ul>
 *   <li>邮箱不存在与密码错误返回同一个错误码，避免账号枚举；</li>
 *   <li>pending（未验证）与 disabled（已禁用）单独返回 {@code AUTH_ACCOUNT_NOT_ACTIVE}；</li>
 *   <li>登录只读，不修改聚合，也不发领域事件。</li>
 * </ul>
 */
@Service
public class AuthApplicationService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    public AuthApplicationService(UserRepository userRepository,
                                  PasswordEncoder passwordEncoder,
                                  JwtTokenService jwtTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    @Transactional(readOnly = true)
    public LoginResult login(String rawEmail, String rawPassword) {
        Email email = Email.of(rawEmail);
        User user = userRepository.findByEmail(email).orElseThrow(InvalidCredentialsException::new);
        if (!passwordEncoder.matches(rawPassword, user.passwordHash().value())) {
            throw new InvalidCredentialsException();
        }
        if (user.status() != UserStatus.ACTIVE) {
            throw new AccountNotActiveException(user.status());
        }
        return new LoginResult(jwtTokenService.issue(user), jwtTokenService.expiresAt(), user);
    }

    @Transactional(readOnly = true)
    public User currentUser(String bearerToken) {
        JwtTokenService.JwtClaims claims = jwtTokenService.parse(bearerToken)
                .orElseThrow(UnauthorizedException::new);
        UserId userId = claims.userId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("登录状态已失效，请重新登录"));
    }

    /** 从 {@code Authorization: Bearer xxx} 中取出令牌；格式不对按未认证处理。 */
    public static String extractBearer(String authorizationHeader) {
        if (authorizationHeader == null) {
            throw new UnauthorizedException();
        }
        String value = authorizationHeader.trim();
        if (!value.regionMatches(true, 0, "Bearer ", 0, 7)) {
            throw new UnauthorizedException("认证头格式应为 Bearer <token>");
        }
        return value.substring(7).trim();
    }

    /** 保留给未来做"按邮箱查用户"的场景。 */
    @Transactional(readOnly = true)
    public User requireUser(UserId userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> EntityNotFoundException.of("用户", userId));
    }
}
