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
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {
    @Bean
    SecurityFilterChain referenceSecurityFilterChain(HttpSecurity http,
            ObjectProvider<ClientRegistrationRepository> registrations, BrowserTokens browser,
            @Value("${springdoc.api-docs.enabled:false}") boolean docsEnabled) throws Exception {
        var authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("authorities");
        authorities.setAuthorityPrefix("");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);

        var clients = registrations.getIfAvailable();
        if (clients != null) {
            var resolver = new DefaultOAuth2AuthorizationRequestResolver(clients, "/oauth2/authorization");
            resolver.setAuthorizationRequestCustomizer(OAuth2AuthorizationRequestCustomizers.withPkce());
            http.oauth2Login(login -> login
                    .authorizationEndpoint(endpoint -> endpoint.authorizationRequestResolver(resolver))
                    .authorizedClientRepository(browser.clients)
                    .successHandler(browser::success)
                    .failureHandler((request, response, error) -> {
                        var reason = error instanceof org.springframework.security.oauth2.core.OAuth2AuthenticationException oauth
                                ? oauth.getError().getErrorCode() : error.getClass().getSimpleName();
                        org.slf4j.LoggerFactory.getLogger(SecurityConfig.class).warn("UAA login failed: {}", reason);
                        response.sendError(401);
                    }));
        }
        return http
                // Keep the authorization request and tokens in the session, never an authenticated principal.
                .securityContext(context -> context.securityContextRepository(new RequestAttributeSecurityContextRepository()))
                .requestCache(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .exceptionHandling(errors -> errors.authenticationEntryPoint(new BearerTokenAuthenticationEntryPoint()))
                .csrf(csrf -> csrf.requireCsrfProtectionMatcher(request ->
                        CsrfFilter.DEFAULT_CSRF_MATCHER.matches(request)
                                && (request.getServletPath().startsWith("/auth/")
                                || (request.getSession(false) != null && request.getHeader("Authorization") == null))))
                .authorizeHttpRequests(authorize -> {
                    if (clients != null) {
                        authorize.requestMatchers(HttpMethod.GET, "/auth/login", "/auth/csrf",
                                        "/oauth2/authorization/reference", "/login/oauth2/code/reference").permitAll()
                                .requestMatchers(HttpMethod.POST, "/auth/refresh", "/auth/logout").permitAll();
                    }
                    if (docsEnabled) {
                        authorize.requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs", "/v3/api-docs/**").permitAll();
                    }
                    authorize
                        .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/info", "/actuator/prometheus")
                        .hasAuthority("reference:metrics:read")
                        .requestMatchers("/api/**", "/auth/current", "/auth/current/authorities").authenticated()
                        .anyRequest().denyAll();
                })
                .oauth2ResourceServer(oauth2 -> oauth2.bearerTokenResolver(browser::resolve)
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
                .build();
    }

    @Bean
    JwtDecoder referenceJwtDecoder(
            @Value("${reference.oauth2.issuer-uri:${reference.security.issuer-uri:}}") String issuer,
            @Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri:${reference.security.jwk-set-uri:}}") String jwkSetUri,
            @Value("${reference.oauth2.audience:${reference.security.audience:reference}}") String audience,
            @Value("${spring.security.oauth2.client.registration.reference.client-id:}") String webClient,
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
                        audiences -> audiences != null && (audiences.contains(audience)
                                || (StringUtils.hasText(webClient) && audiences.contains(webClient)))),
                new JwtClaimValidator<Object>("authorities", claim -> claim instanceof List<?> values
                        && values.stream().allMatch(String.class::isInstance)),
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

}
