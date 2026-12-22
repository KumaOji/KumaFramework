package com.kuma.cloud.blog.config;

import com.kuma.boot.security.spring.oauth2.UaaJwtDecoders;
import com.kuma.cloud.blog.security.JwtDenylistService;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.security.oauth2.jwt.JwtDecoder;

@Configuration
public class JwtConfig {

    @Bean
    @RefreshScope(proxyMode = ScopedProxyMode.INTERFACES)
    public JwtDecoder blogJwtDecoder(
            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") String jwkSetUri,
            @Value("${blog.oauth2.issuer-uri}") String issuerUri,
            @Value("${blog.oauth2.audience:blog}") String audience,
            JwtDenylistService denylistService) {
        return UaaJwtDecoders.create(jwkSetUri, issuerUri, List.of(audience), denylistService);
    }
}
