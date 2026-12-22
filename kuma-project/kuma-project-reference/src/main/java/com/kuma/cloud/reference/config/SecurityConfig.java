package com.kuma.cloud.reference.config;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfFilter;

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
}
