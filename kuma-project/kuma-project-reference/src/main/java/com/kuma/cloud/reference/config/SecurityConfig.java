package com.kuma.cloud.reference.config;

import jakarta.servlet.DispatcherType;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {
    static final String DEMO_PROFILE = "reference-demo";

    @Bean
    @Profile("!" + DEMO_PROFILE)
    SecurityFilterChain referenceSecurityFilterChain(HttpSecurity http) throws Exception {
        var authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("authorities");
        authorities.setAuthorityPrefix("");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);

        return stateless(http)
                .authorizeHttpRequests(authorize -> authorize
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/info", "/actuator/prometheus")
                        .hasAuthority("reference:metrics:read")
                        .requestMatchers(HttpMethod.GET, "/api/orders", "/api/orders/*")
                        .hasAuthority("reference:orders:read")
                        .requestMatchers(HttpMethod.POST, "/api/orders", "/api/orders/*/confirm")
                        .hasAuthority("reference:orders:write")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }

    @Bean
    @Profile("!" + DEMO_PROFILE)
    JwtDecoder referenceJwtDecoder(
            @Value("${reference.oauth2.issuer-uri:${reference.security.issuer-uri:}}") String issuer,
            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri:${reference.security.jwk-set-uri:}}") String jwkSetUri,
            @Value("${reference.oauth2.audience:${reference.security.audience:reference}}") String audience,
            @Value("${kuma.boot.security.oauth2.endpoint.uaa-service-name:}") String serviceName,
            @Value("${REFERENCE_UAA_JWK_SET_URI:}") String override,
            ObjectProvider<DiscoveryClient> discovery) {
        Assert.hasText(issuer, "reference.oauth2.issuer-uri is required");
        Assert.hasText(audience, "reference.oauth2.audience is required");
        String jwks = resolveJwks(override, serviceName, discovery.getIfAvailable(), jwkSetUri, issuer);
        var decoder = NimbusJwtDecoder.withJwkSetUri(jwks).jwsAlgorithm(SignatureAlgorithm.RS256).build();
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                new JwtClaimValidator<List<String>>(JwtClaimNames.AUD,
                        audiences -> audiences != null && audiences.contains(audience)),
                new JwtClaimValidator<String>(JwtClaimNames.SUB, StringUtils::hasText),
                new JwtClaimValidator<Instant>(JwtClaimNames.EXP, Objects::nonNull)));
        return decoder;
    }

    static String resolveJwks(String override, String serviceName, DiscoveryClient discovery,
            String configuredUri, String issuer) {
        if (StringUtils.hasText(override)) return override;
        if (StringUtils.hasText(serviceName) && discovery != null) {
            var instances = discovery.getInstances(serviceName);
            if (!instances.isEmpty()) {
                var instance = instances.getFirst();
                org.slf4j.LoggerFactory.getLogger(SecurityConfig.class).info(
                        "Resolved UAA JWKS via {} at {}:{}", serviceName, instance.getHost(), instance.getPort());
                return instance.getUri().resolve("/oauth2/jwks").toString();
            }
        }
        if (StringUtils.hasText(configuredUri)) return configuredUri;
        return (issuer.endsWith("/") ? issuer : issuer + "/") + "oauth2/jwks";
    }

    @Bean
    @Profile(DEMO_PROFILE)
    SecurityFilterChain referenceDemoSecurityFilterChain(HttpSecurity http) throws Exception {
        return stateless(http).authorizeHttpRequests(authorize -> authorize.anyRequest().permitAll()).build();
    }

    private HttpSecurity stateless(HttpSecurity http) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    }
}
