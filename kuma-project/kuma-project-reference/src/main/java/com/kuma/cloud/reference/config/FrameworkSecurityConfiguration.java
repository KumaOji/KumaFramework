package com.kuma.cloud.reference.config;

import com.kuma.boot.security.spring.access.expression.AuthorizeCheckService;
import com.kuma.boot.security.spring.access.expression.AuthorizeExpressionHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@Configuration(proxyBeanMethods = false)
@EnableMethodSecurity
public class FrameworkSecurityConfiguration {
    @Bean
    static AuthorizeExpressionHandler methodSecurityExpressionHandler() {
        return new AuthorizeExpressionHandler();
    }

    @Bean
    AuthorizeCheckService authorizeCheck() {
        // Only use the authenticated principal, never merge permissions from Redis.
        return new AuthorizeCheckService(null);
    }
}
