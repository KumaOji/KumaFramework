package com.kuma.cloud.reference.config;

import com.kuma.boot.security.spring.autoconfigure.RefreshingOAuth2ClientConfiguration;
import com.kuma.boot.security.spring.autoconfigure.cloud.UaaJwkSetUris;
import com.kuma.boot.security.spring.oauth2.RedisTokenDenylist;
import com.kuma.boot.security.spring.oauth2.UaaJwtDecoders;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.ScopedProxyMode;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
public class JwtConfig {
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty("spring.security.oauth2.client.registration.reference.client-id")
    @Import(RefreshingOAuth2ClientConfiguration.class)
    static class BrowserClient {}

    @Bean
    @ConditionalOnProperty(name = "reference.oauth2.denylist-enabled", havingValue = "true")
    RedisTokenDenylist referenceDenylist(StringRedisTemplate redis) {
        return new RedisTokenDenylist(redis, "reference", Duration.ofDays(30));
    }

    @Bean
    @RefreshScope(proxyMode = ScopedProxyMode.INTERFACES)
    JwtDecoder referenceJwtDecoder(
            @Value("${reference.oauth2.issuer-uri:${reference.security.issuer-uri:}}") String issuer,
            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri:${reference.security.jwk-set-uri:}}") String jwkSetUri,
            @Value("${reference.oauth2.audience:${reference.security.audience:reference}}") String audience,
            @Value("${spring.security.oauth2.client.registration.reference.client-id:}") String webClient,
            @Value("${kuma.boot.security.oauth2.endpoint.uaa-service-name:}") String serviceName,
            @Value("${REFERENCE_UAA_JWK_SET_URI:}") String override,
            ObjectProvider<DiscoveryClient> discovery, ObjectProvider<RedisTokenDenylist> denylist) {
        Assert.hasText(issuer, "reference.oauth2.issuer-uri is required");
        Assert.hasText(audience, "reference.oauth2.audience is required");
        String jwks = UaaJwkSetUris.resolve(override, serviceName, discovery.getIfAvailable(), jwkSetUri, issuer);
        var audiences = StringUtils.hasText(webClient) ? List.of(audience, webClient) : List.of(audience);
        return UaaJwtDecoders.create(jwks, issuer, audiences, denylist.getIfAvailable(),
                new JwtClaimValidator<Object>("authorities", claim -> claim instanceof List<?> values
                        && values.stream().allMatch(String.class::isInstance)),
                new JwtClaimValidator<String>(JwtClaimNames.SUB, StringUtils::hasText),
                new JwtClaimValidator<Instant>(JwtClaimNames.EXP, Objects::nonNull));
    }
}
