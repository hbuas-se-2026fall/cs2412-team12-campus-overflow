package com.campusoverflow.identity.application;

import com.campusoverflow.identity.domain.model.User;
import com.campusoverflow.shared.identity.UserId;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 轻量 JWT 签发/校验（HS256，纯 JDK 实现，不引入额外依赖）。
 *
 * <p>为什么不用 Spring Security：本项目只有"登录 + 拿令牌"一个需求，
 * 引入完整的过滤器链会带来 CSRF、默认登录页等额外配置；用 80 行 HMAC 足够，
 * 且算法、过期、常量时间比较都在这里一处可控。</p>
 *
 * <p>令牌载荷：{@code sub}=用户 ID、{@code nick}=昵称、{@code iat}/{@code exp}=签发/过期时间（秒）。</p>
 */
@Service
public class JwtTokenService {

    private static final String HEADER_JSON = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";

    private final byte[] secret;
    private final Duration ttl;
    private final Clock clock;
    private final ObjectMapper objectMapper;

    public JwtTokenService(@Value("${campus-overflow.auth.jwt-secret}") String secret,
                           @Value("${campus-overflow.auth.token-ttl:PT2H}") Duration ttl,
                           Clock clock,
                           ObjectMapper objectMapper) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalArgumentException("JWT 密钥至少需要 32 字节");
        }
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.ttl = ttl;
        this.clock = clock;
        this.objectMapper = objectMapper;
    }

    /** 签发令牌；过期时间 = 当前时间 + ttl。 */
    public String issue(User user) {
        Instant now = clock.instant();
        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sub", user.id().asString());
        claims.put("nick", user.nickname().value());
        claims.put("iat", now.getEpochSecond());
        claims.put("exp", now.plus(ttl).getEpochSecond());
        try {
            String header = base64Url(HEADER_JSON.getBytes(StandardCharsets.UTF_8));
            String payload = base64Url(objectMapper.writeValueAsBytes(claims));
            String signingInput = header + "." + payload;
            return signingInput + "." + base64Url(hmac(signingInput));
        } catch (Exception ex) {
            throw new IllegalStateException("签发令牌失败", ex);
        }
    }

    public Instant expiresAt() {
        return clock.instant().plus(ttl);
    }

    /** 校验令牌：签名、格式、过期。任一项不满足返回 empty。 */
    public Optional<JwtClaims> parse(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            return Optional.empty();
        }
        String signingInput = parts[0] + "." + parts[1];
        if (!MessageDigest.isEqual(hmac(signingInput), decode(parts[2]))) {
            return Optional.empty();
        }
        try {
            Map<?, ?> claims = objectMapper.readValue(decode(parts[1]), Map.class);
            String sub = String.valueOf(claims.get("sub"));
            long exp = ((Number) claims.get("exp")).longValue();
            if (clock.instant().getEpochSecond() >= exp) {
                return Optional.empty();
            }
            return Optional.of(new JwtClaims(UserId.of(sub),
                    String.valueOf(claims.get("nick")), Instant.ofEpochSecond(exp)));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private byte[] hmac(String input) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret, "HmacSHA256"));
            return mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
        } catch (Exception ex) {
            throw new IllegalStateException("计算签名失败", ex);
        }
    }

    private static String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static byte[] decode(String value) {
        try {
            return Base64.getUrlDecoder().decode(value);
        } catch (IllegalArgumentException ex) {
            return new byte[0];
        }
    }

    /** 解析后的令牌内容。 */
    public record JwtClaims(UserId userId, String nickname, Instant expiresAt) {
    }
}
