package com.campusoverflow.identity.application;

import com.campusoverflow.identity.application.exception.AccountNotActiveException;
import com.campusoverflow.identity.application.exception.InvalidCredentialsException;
import com.campusoverflow.identity.application.exception.UnauthorizedException;
import com.campusoverflow.identity.domain.model.Email;
import com.campusoverflow.identity.domain.model.Nickname;
import com.campusoverflow.identity.domain.model.PasswordHash;
import com.campusoverflow.identity.domain.model.User;
import com.campusoverflow.identity.domain.model.UserStatus;
import com.campusoverflow.identity.domain.repository.UserRepository;
import com.campusoverflow.identity.domain.service.PasswordEncoder;
import com.campusoverflow.shared.identity.UserId;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 认证应用服务单元测试：密码校验、账号状态、令牌解析。
 */
@ExtendWith(MockitoExtension.class)
class AuthApplicationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-09T02:00:00Z");
    private static final String SECRET = "test-secret-at-least-32-bytes-long-0123456789";

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private JwtTokenService jwt;
    private AuthApplicationService service;

    @BeforeEach
    void setUp() {
        jwt = new JwtTokenService(SECRET, Duration.ofHours(2), Clock.fixed(NOW, ZoneOffset.UTC),
                new ObjectMapper());
        service = new AuthApplicationService(userRepository, passwordEncoder, jwt);
    }

    private static User user(UserStatus status) {
        return User.rehydrate(UserId.newId(), Email.of("auth@hbuas.edu.cn"), Nickname.of("认证同学"),
                PasswordHash.of("$2a$10$hash"), status, NOW.minusSeconds(3600), NOW.minusSeconds(3600));
    }

    @Test
    @DisplayName("登录成功：返回令牌，令牌可解析出用户 ID，过期时间为 2 小时后")
    void loginIssuesToken() {
        User user = user(UserStatus.ACTIVE);
        when(userRepository.findByEmail(any(Email.class))).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("abc12345", "$2a$10$hash")).thenReturn(true);

        LoginResult result = service.login("auth@hbuas.edu.cn", "abc12345");

        assertTrue(result.token().contains("."));
        assertEquals(NOW.plus(Duration.ofHours(2)), result.expiresAt());
        assertEquals(user.id(), jwt.parse(result.token()).orElseThrow().userId());
    }

    @Test
    @DisplayName("密码错误：抛 AUTH_INVALID_CREDENTIALS")
    void wrongPasswordRejected() {
        when(userRepository.findByEmail(any(Email.class))).thenReturn(Optional.of(user(UserStatus.ACTIVE)));
        when(passwordEncoder.matches("bad-password", "$2a$10$hash")).thenReturn(false);

        InvalidCredentialsException ex = assertThrows(InvalidCredentialsException.class,
                () -> service.login("auth@hbuas.edu.cn", "bad-password"));
        assertEquals(InvalidCredentialsException.CODE, ex.code());
    }

    @Test
    @DisplayName("邮箱不存在：与密码错误同一个错误码，避免账号枚举")
    void unknownEmailRejected() {
        when(userRepository.findByEmail(any(Email.class))).thenReturn(Optional.empty());

        InvalidCredentialsException ex = assertThrows(InvalidCredentialsException.class,
                () -> service.login("nobody@hbuas.edu.cn", "abc12345"));
        assertEquals(InvalidCredentialsException.CODE, ex.code());
    }

    @Test
    @DisplayName("邮箱未验证（pending）：抛 AUTH_ACCOUNT_NOT_ACTIVE")
    void pendingAccountRejected() {
        when(userRepository.findByEmail(any(Email.class))).thenReturn(Optional.of(user(UserStatus.PENDING)));
        when(passwordEncoder.matches("abc12345", "$2a$10$hash")).thenReturn(true);

        AccountNotActiveException ex = assertThrows(AccountNotActiveException.class,
                () -> service.login("auth@hbuas.edu.cn", "abc12345"));
        assertEquals(AccountNotActiveException.CODE, ex.code());
    }

    @Test
    @DisplayName("已禁用账号：同样不可登录")
    void disabledAccountRejected() {
        when(userRepository.findByEmail(any(Email.class))).thenReturn(Optional.of(user(UserStatus.DISABLED)));
        when(passwordEncoder.matches("abc12345", "$2a$10$hash")).thenReturn(true);

        assertThrows(AccountNotActiveException.class,
                () -> service.login("auth@hbuas.edu.cn", "abc12345"));
    }

    @Test
    @DisplayName("按令牌取用户：签名正确返回用户，篡改令牌抛 AUTH_UNAUTHORIZED")
    void currentUserByToken() {
        User user = user(UserStatus.ACTIVE);
        when(userRepository.findById(user.id())).thenReturn(Optional.of(user));
        String token = jwt.issue(user);

        assertEquals(user.id(), service.currentUser(token).id());

        UnauthorizedException ex = assertThrows(UnauthorizedException.class,
                () -> service.currentUser(token + "tampered"));
        assertEquals(UnauthorizedException.CODE, ex.code());
    }

    @Test
    @DisplayName("Bearer 头解析：缺头、格式错都按未认证处理")
    void bearerExtraction() {
        assertEquals("abc", AuthApplicationService.extractBearer("Bearer abc"));
        assertThrows(UnauthorizedException.class, () -> AuthApplicationService.extractBearer(null));
        assertThrows(UnauthorizedException.class, () -> AuthApplicationService.extractBearer("abc"));
    }
}
