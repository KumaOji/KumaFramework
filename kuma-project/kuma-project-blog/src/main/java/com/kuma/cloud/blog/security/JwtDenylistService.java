package com.kuma.cloud.blog.security;

import com.kuma.boot.security.spring.oauth2.RedisTokenDenylist;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@RefreshScope
@Service
public class JwtDenylistService extends RedisTokenDenylist {
    public JwtDenylistService(
            StringRedisTemplate redisTemplate,
            @Value("${blog.oauth2.refresh-token-max-age:30d}") Duration refreshTokenTtl) {
        super(redisTemplate, "blog", refreshTokenTtl);
    }
}
