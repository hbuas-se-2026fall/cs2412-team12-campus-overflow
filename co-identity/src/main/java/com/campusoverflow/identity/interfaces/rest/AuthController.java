package com.campusoverflow.identity.interfaces.rest;

import com.campusoverflow.identity.application.AuthApplicationService;
import com.campusoverflow.identity.application.LoginResult;
import com.campusoverflow.identity.interfaces.rest.dto.LoginRequest;
import com.campusoverflow.identity.interfaces.rest.dto.LoginResponse;
import com.campusoverflow.identity.interfaces.rest.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口（US-02）：
 * <ul>
 *   <li>{@code POST /api/v1/auth/login}：邮箱 + 密码换令牌；</li>
 *   <li>{@code GET  /api/v1/auth/me}：用令牌取当前用户（前端刷新页面时校验会话）。</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthApplicationService authApplicationService;

    public AuthController(AuthApplicationService authApplicationService) {
        this.authApplicationService = authApplicationService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        LoginResult result = authApplicationService.login(request.email(), request.password());
        return new LoginResponse(result.token(), result.expiresAt(), UserResponse.from(result.user()));
    }

    @GetMapping("/me")
    public UserResponse me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        String token = AuthApplicationService.extractBearer(authorization);
        return UserResponse.from(authApplicationService.currentUser(token));
    }
}
