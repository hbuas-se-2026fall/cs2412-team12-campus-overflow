package com.campusoverflow.bootstrap;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 认证接口集成测试（US-02）：
 * 注册 → 验证 → 登录 → 用令牌访问 /auth/me；
 * 以及密码错误、未验证账号、缺少令牌三条失败路径。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String register(String email, String nickname) throws Exception {
        var result = mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", email, "nickname", nickname, "password", "abc12345"))))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    private void verify(String userId) throws Exception {
        mockMvc.perform(post("/api/v1/users/{id}/email-verification", userId))
                .andExpect(status().isOk());
    }

    private String login(String email, String password) throws Exception {
        var result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        return body.get("token").asText();
    }

    @Test
    @DisplayName("注册 → 验证 → 登录 → /auth/me 返回本人")
    void loginAndFetchCurrentUser() throws Exception {
        String email = "auth-" + UUID.randomUUID() + "@hbuas.edu.cn";
        String userId = register(email, "认证同学");
        verify(userId);

        String token = login(email, "abc12345");

        var me = mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email))
                .andReturn();
        JsonNode body = objectMapper.readTree(me.getResponse().getContentAsString());
        assertEquals(userId, body.get("id").asText());
    }

    @Test
    @DisplayName("密码错误：401 AUTH_INVALID_CREDENTIALS")
    void wrongPassword() throws Exception {
        String email = "auth-bad-" + UUID.randomUUID() + "@hbuas.edu.cn";
        String userId = register(email, "密码错同学");
        verify(userId);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "wrong-pass"))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_CREDENTIALS"));
    }

    @Test
    @DisplayName("邮箱未验证：403 AUTH_ACCOUNT_NOT_ACTIVE")
    void pendingAccount() throws Exception {
        String email = "auth-pending-" + UUID.randomUUID() + "@hbuas.edu.cn";
        register(email, "待验证同学");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", "abc12345"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_ACCOUNT_NOT_ACTIVE"));
    }

    @Test
    @DisplayName("缺少令牌：401 AUTH_UNAUTHORIZED")
    void missingToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }

    @Test
    @DisplayName("伪造令牌：401")
    void tamperedToken() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer a.b.c"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_UNAUTHORIZED"));
    }
}
