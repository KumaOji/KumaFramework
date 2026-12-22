package com.kuma.cloud.reference.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.endpoint.OAuth2RefreshTokenGrantRequest;
import org.springframework.security.oauth2.client.endpoint.RestClientRefreshTokenTokenResponseClient;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;

@Component
public class BrowserTokens {
    final HttpSessionOAuth2AuthorizedClientRepository clients = new HttpSessionOAuth2AuthorizedClientRepository();
    private final DefaultBearerTokenResolver bearer = new DefaultBearerTokenResolver();
    private final RestClientRefreshTokenTokenResponseClient refresh = new RestClientRefreshTokenTokenResponseClient();
    private final JwtDecoder decoder;

    BrowserTokens(JwtDecoder decoder) {
        this.decoder = decoder;
    }

    private OAuth2AuthorizedClient current(HttpServletRequest request) {
        return clients.loadAuthorizedClient("reference", null, request);
    }

    String resolve(HttpServletRequest request) {
        if (request.getHeader("Authorization") != null) return bearer.resolve(request);
        String path = request.getServletPath();
        if (!path.startsWith("/api/") && !path.startsWith("/auth/current") && !path.startsWith("/actuator/")) {
            return null;
        }
        var client = current(request);
        return client == null ? null : client.getAccessToken().getTokenValue();
    }

    void success(HttpServletRequest request, HttpServletResponse response, Authentication user) throws IOException {
        var client = current(request);
        try {
            if (client != null && user.getName().equals(decoder.decode(client.getAccessToken().getTokenValue()).getSubject())) {
                response.sendRedirect(request.getContextPath() + "/auth/current");
                return;
            }
        } catch (JwtException ignored) {
            // Never establish a browser session with an invalid UAA access token.
        }
        invalidate(request);
        response.sendError(401);
    }

    public boolean refresh(HttpServletRequest request, HttpServletResponse response) {
        var client = current(request);
        if (client == null || client.getRefreshToken() == null) return false;
        try {
            var registration = client.getClientRegistration();
            var tokens = refresh.getTokenResponse(new OAuth2RefreshTokenGrantRequest(
                    registration, client.getAccessToken(), client.getRefreshToken()));
            var jwt = decoder.decode(tokens.getAccessToken().getTokenValue());
            if (!client.getPrincipalName().equals(jwt.getSubject())) {
                invalidate(request);
                return false;
            }
            var rotated = tokens.getRefreshToken() != null ? tokens.getRefreshToken() : client.getRefreshToken();
            clients.saveAuthorizedClient(new OAuth2AuthorizedClient(registration, client.getPrincipalName(),
                    tokens.getAccessToken(), rotated), null, request, response);
            return true;
        } catch (OAuth2AuthorizationException | JwtException ex) {
            invalidate(request);
            return false;
        }
    }

    public void logout(HttpServletRequest request) {
        var client = current(request);
        invalidate(request);
        if (client == null || client.getRefreshToken() == null) return;
        var registration = client.getClientRegistration();
        var form = new LinkedMultiValueMap<String, String>();
        form.add("token", client.getRefreshToken().getTokenValue());
        form.add("token_type_hint", "refresh_token");
        try {
            RestClient.create().post()
                    .uri(java.net.URI.create(registration.getProviderDetails().getTokenUri()).resolve("revoke"))
                    .headers(headers -> headers.setBasicAuth(registration.getClientId(), registration.getClientSecret()))
                    .body(form).retrieve().toBodilessEntity();
        } catch (RestClientException ex) {
            org.slf4j.LoggerFactory.getLogger(BrowserTokens.class).warn("UAA refresh token revocation failed");
        }
    }

    private static void invalidate(HttpServletRequest request) {
        var session = request.getSession(false);
        if (session != null) session.invalidate();
    }
}
