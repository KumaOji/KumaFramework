package com.kuma.boot.security.spring.oauth2;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;

/** Store only token digests under an application-specific prefix. */
public class RedisTokenDenylist {
    private final String jwtPrefix;
    private final String refreshPrefix;
    private final StringRedisTemplate redisTemplate;
    private final Duration refreshTokenTtl;

    public RedisTokenDenylist(StringRedisTemplate redisTemplate, String namespace, Duration refreshTokenTtl) {
        this.redisTemplate = redisTemplate;
        this.jwtPrefix = namespace + ":jwt:deny:";
        this.refreshPrefix = namespace + ":refresh:deny:";
        this.refreshTokenTtl = refreshTokenTtl;
    }

    public void revoke(Jwt jwt) {
        revoke(jwt.getTokenValue(), jwt.getExpiresAt());
    }

    public void revoke(String token, Instant expiresAt) {
        if (expiresAt == null) {
            return;
        }
        Duration ttl = Duration.between(Instant.now(), expiresAt);
        if (ttl.isNegative() || ttl.isZero()) {
            return;
        }
        redisTemplate.opsForValue().set(jwtKey(token), "1", ttl);
    }

    public boolean isRevoked(Jwt jwt) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(jwtKey(jwt.getTokenValue())));
    }

    /**
     * 将不透明 Refresh Token 加入本地黑名单，TTL 覆盖其最大有效期。
     * UAA 撤销失败时，本地刷新接口仍会拒绝该 Token。
     */
    public void revokeRefreshToken(String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            return;
        }
        redisTemplate.opsForValue().set(refreshKey(refreshToken), "1", refreshTokenTtl);
    }

    public boolean isRefreshTokenRevoked(String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            return false;
        }
        return Boolean.TRUE.equals(redisTemplate.hasKey(refreshKey(refreshToken)));
    }

    private String jwtKey(String token) {
        return jwtPrefix + sha256(token);
    }

    private String refreshKey(String token) {
        return refreshPrefix + sha256(token);
    }

    private String sha256(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("JVM 不支持 SHA-256", exception);
        }
    }
}
