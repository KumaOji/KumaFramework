package com.kuma.cloud.reference;

import com.kuma.boot.auditlog.core.AuditLogStore;
import com.kuma.boot.auditlog.model.AuditLogEntry;
import com.kuma.boot.common.model.result.PageResultRecord;
import com.kuma.boot.security.spring.access.expression.Authorize;
import com.kuma.boot.security.spring.oauth2.RedisTokenDenylist;
import com.kuma.cloud.reference.controller.OrderController;
import com.kuma.cloud.reference.domain.enums.DataScope;
import com.kuma.cloud.reference.domain.vo.OrderVO;
import com.kuma.cloud.reference.service.OrderService;
import java.math.BigDecimal;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.context.scope.refresh.RefreshScope;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@Import(TestUaa.class)
@ActiveProfiles("local")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"kuma.boot.actuator.managedresource.enabled=false",
            "spring.security.oauth2.client.registration.reference.client-id=reference-web",
            "spring.security.oauth2.client.registration.reference.client-secret=test",
            "spring.security.oauth2.client.registration.reference.provider=uaa",
            "spring.security.oauth2.client.provider.uaa.user-name-attribute=sub",
            "spring.security.oauth2.client.registration.reference.authorization-grant-type=authorization_code",
            "spring.security.oauth2.client.registration.reference.redirect-uri={baseUrl}/login/oauth2/code/{registrationId}",
            "spring.security.oauth2.client.registration.reference.scope=openid,profile,offline_access",
            "spring.security.oauth2.client.provider.uaa.authorization-uri=${reference.oauth2.issuer-uri}/oauth2/authorize",
            "spring.security.oauth2.client.provider.uaa.token-uri=${reference.oauth2.issuer-uri}/oauth2/token",
            "spring.security.oauth2.client.provider.uaa.jwk-set-uri=${reference.oauth2.issuer-uri}/oauth2/jwks",
            "spring.security.oauth2.client.provider.uaa.user-info-uri=${reference.oauth2.issuer-uri}/userinfo"})
class ReferenceSecurityTest {
    private static final String ORDERS = "/api/orders";
    private static final String READ = "reference:orders:read";
    private static final String WRITE = "reference:orders:write";
    private static final String MAIN = "reference:scope:main";
    private static final String SANDBOX = "reference:scope:sandbox";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
    @Autowired TestUaa uaa;
    @LocalServerPort int port;
    @MockitoBean OrderService orders;
    @MockitoBean AuditLogStore auditLog;
    @MockitoBean RedisTokenDenylist denylist;

    @AfterAll
    static void stopHttpClient() {
        HTTP.shutdownNow();
    }

    @Test
    void existingSecurityChainPicksUpUpdatedAudienceAndClient(@Autowired ConfigurableEnvironment environment,
            @Autowired RefreshScope scope, @Autowired ClientRegistrationRepository clients) throws Exception {
        String path = "/auth/current";
        String original = uaa.token(READ);
        assertStatus(200, "GET", path, original);
        assertEquals("test", clients.findByRegistrationId("reference").getClientSecret());
        var properties = environment.getPropertySources();
        properties.addFirst(new MapPropertySource("oauthRefreshTest", Map.of(
                "reference.oauth2.audience", "changed",
                "spring.security.oauth2.client.registration.reference.client-secret", "rotated")));
        try {
            scope.refresh("referenceJwtDecoder");
            scope.refresh("clientRegistrationRepository");
            assertStatus(401, "GET", path, original);
            assertStatus(200, "GET", path, uaa.signedToken(uaa.issuer, "changed", "alice",
                    Instant.now().plusSeconds(300), READ));
            assertEquals("rotated", clients.findByRegistrationId("reference").getClientSecret());
        } finally {
            properties.remove("oauthRefreshTest");
            scope.refresh("referenceJwtDecoder");
            scope.refresh("clientRegistrationRepository");
        }
    }

    @Test
    void callbackRequiresMatchingBrowserState() throws Exception {
        assertStatus(401, "GET", "/login/oauth2/code/reference?code=test&state=unknown", null);
        assertStatus(401, "GET", "/auth/current", null);
    }

    @Test
    void browserUsesPkceJwtCsrfRefreshAndLogout() throws Exception {
        try (var browser = HttpClient.newBuilder().cookieHandler(new CookieManager()).build()) {
            URI base = URI.create("http://127.0.0.1:" + port);
            var body = HttpResponse.BodyHandlers.ofString();
            var login = browser.send(HttpRequest.newBuilder(base.resolve("/auth/login")).build(), body);
            assertEquals(302, login.statusCode());
            var redirect = browser.send(HttpRequest.newBuilder(base.resolve(
                    login.headers().firstValue("Location").orElseThrow())).build(), body);
            var query = UriComponentsBuilder.fromUriString(redirect.headers().firstValue("Location").orElseThrow())
                    .build().getQueryParams();
            assertEquals("S256", query.getFirst("code_challenge_method"));
            uaa.nonce = query.getFirst("nonce");
            var callback = base.resolve("/login/oauth2/code/reference?code=test&state=" + query.getFirst("state"));
            var loggedIn = browser.send(HttpRequest.newBuilder(callback).build(), body);
            assertEquals(302, loggedIn.statusCode(), loggedIn.body());
            var current = HttpRequest.newBuilder(base.resolve("/auth/current")).build();
            assertTrue(browser.send(current, body).body().contains("alice"));
            var explicit = uaa.signedToken(uaa.issuer, "reference", "bob", Instant.now().plusSeconds(300), READ);
            var other = HttpRequest.newBuilder(current.uri()).header("Authorization", "Bearer " + explicit).build();
            assertTrue(browser.send(other, body).body().contains("bob"));
            assertTrue(browser.send(current, body).body().contains("alice"));
            when(orders.get(1L, DataScope.MAIN)).thenReturn(order("CREATED"));
            assertEquals(200, browser.send(HttpRequest.newBuilder(base.resolve(ORDERS + "/1")).build(), body).statusCode());
            assertEquals(403, browser.send(HttpRequest.newBuilder(base.resolve(ORDERS + "/1?scope=SANDBOX"))
                    .build(), body).statusCode());
            var post = HttpRequest.newBuilder().POST(HttpRequest.BodyPublishers.noBody());
            assertEquals(403, browser.send(post.uri(base.resolve(ORDERS + "/1/confirm")).build(), body).statusCode());
            assertEquals(403, browser.send(post.uri(base.resolve("/auth/logout")).build(), body).statusCode());
            assertEquals(403, browser.send(post.uri(base.resolve("/auth/refresh")).build(), body).statusCode());
            var csrf = browser.send(HttpRequest.newBuilder(base.resolve("/auth/csrf")).build(), body);
            var data = JsonMapper.builder().build().readTree(csrf.body());
            post.header(data.path("headerName").asString(), data.path("token").asString());
            assertEquals(204, browser.send(post.uri(base.resolve("/auth/refresh")).build(), body).statusCode());
            assertEquals(200, browser.send(current, body).statusCode());
            assertEquals(204, browser.send(post.uri(base.resolve("/auth/logout")).build(), body).statusCode());
            assertTrue(uaa.revoked);
            verify(denylist).revoke(any(String.class), any(Instant.class));
            verify(denylist).revokeRefreshToken("rotated");
            assertEquals(401, browser.send(current, body).statusCode());
        }
    }

    @Test
    void rejectsAnonymousOrdersAndMetricsButAllowsHealth() throws Exception {
        var response = request("GET", ORDERS, null);
        assertEquals(401, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("WWW-Authenticate").orElseThrow().startsWith("Bearer"));
        assertStatus(401, "POST", ORDERS, null);
        assertStatus(401, "GET", "/actuator/prometheus", null);
        assertStatus(401, "GET", "/swagger-ui/index.html", null);
        assertStatus(403, "GET", "/v3/api-docs", uaa.token(READ, MAIN));
        assertStatus(403, "GET", "/actuator/prometheus", uaa.token(READ, MAIN));
        assertStatus(200, "GET", "/actuator/prometheus", uaa.token("reference:metrics:read"));
        assertStatus(200, "GET", "/actuator/health", null);
        verifyNoInteractions(orders);
    }

    @Test
    void validatesIssuerAudienceExpirationAndSubject() throws Exception {
        Instant future = Instant.now().plusSeconds(300);
        assertStatus(401, "GET", ORDERS, uaa.signedToken(uaa.issuer + "/other", "reference", "alice", future, READ, MAIN));
        assertStatus(401, "GET", ORDERS, uaa.signedToken(uaa.issuer, "blog", "alice", future, READ, MAIN));
        assertStatus(401, "GET", ORDERS,
                uaa.signedToken(uaa.issuer, "reference", "alice", Instant.now().minusSeconds(300), READ, MAIN));
        assertStatus(401, "GET", ORDERS, uaa.signedToken(uaa.issuer, "reference", "alice", null, READ, MAIN));
        assertStatus(401, "GET", ORDERS, uaa.signedToken(uaa.issuer, "reference", null, future, READ, MAIN));
        verifyNoInteractions(orders);
    }

    @Test
    void everyApiHandlerDeclaresPermissions(
            @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings) {
        var handlers = mappings.getHandlerMethods().entrySet().stream()
                .filter(entry -> entry.getKey().getPatternValues().stream()
                        .anyMatch(path -> path.equals("/api") || path.startsWith("/api/")))
                .toList();
        assertTrue(!handlers.isEmpty(), "No /api handlers found");
        for (var entry : handlers) {
            var method = entry.getValue().getMethod();
            var rule = method.getAnnotation(Authorize.class);
            assertTrue(rule != null && rule.value().length > 0, () -> "Missing @Authorize on " + method);
        }
    }

    @Test
    void frameworkGrantsOrderAccessButStillRequiresTheRequestedScope() throws Exception {
        assertStatus(403, "GET", ORDERS + "/1", uaa.token("ROLE_ADMIN"));
        assertStatus(403, "GET", ORDERS + "/1", uaa.token("reference:*", SANDBOX));
        verifyNoInteractions(orders);

        when(orders.get(1L, DataScope.MAIN)).thenReturn(order("CREATED"));
        assertStatus(200, "GET", ORDERS + "/1", uaa.token("ROLE_ADMIN", MAIN));
        assertStatus(200, "GET", ORDERS + "/1", uaa.token("reference:*", MAIN));
    }

    @Test
    void authorizeRejectsDirectControllerCallsEvenWithValidScope(@Autowired OrderController controller) {
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(
                "alice", null, List.of(new SimpleGrantedAuthority(MAIN))));
        SecurityContextHolder.setContext(context);
        try {
            assertThrows(AccessDeniedException.class, () -> controller.get(1L, DataScope.MAIN));
            assertThrows(AccessDeniedException.class, () -> controller.confirm(1L, DataScope.MAIN));
            verifyNoInteractions(orders);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void checksDataScopeBeforeAsyncReadsAndSeparatesReadAndWrite() throws Exception {
        String reader = uaa.token(READ, MAIN);
        assertStatus(403, "GET", ORDERS + "?scope=SANDBOX", reader);
        assertStatus(403, "GET", ORDERS + "/1?scope=SANDBOX", reader);
        assertStatus(403, "POST", ORDERS, reader);
        assertStatus(403, "POST", ORDERS + "?scope=SANDBOX", uaa.token(WRITE, MAIN));
        assertStatus(403, "POST", ORDERS + "/1/confirm?scope=SANDBOX", uaa.token(WRITE, MAIN));
        assertStatus(403, "GET", ORDERS + "/1", uaa.token(WRITE, MAIN));
        assertStatus(403, "GET", ORDERS + "/1", uaa.token(READ, SANDBOX));
        verifyNoInteractions(orders);

        when(orders.get(1L, DataScope.MAIN)).thenReturn(order("CREATED"));
        when(orders.page(any())).thenReturn(new PageResultRecord<>(0, 0, 1, 20, List.of()));
        assertStatus(200, "GET", ORDERS + "/1", reader);
        assertStatus(200, "GET", ORDERS, reader);
        verify(orders).get(1L, DataScope.MAIN);
    }

    @Test
    void auditUsesTheVerifiedSubjectForWrites() throws Exception {
        when(orders.create(any(), eq(DataScope.SANDBOX))).thenReturn(order("CREATED"));
        when(orders.confirm(1L, DataScope.SANDBOX)).thenReturn(order("CONFIRMED"));
        String writer = uaa.token(WRITE, SANDBOX);
        assertStatus(201, "POST", ORDERS + "?scope=SANDBOX", writer);
        assertStatus(200, "POST", ORDERS + "/1/confirm?scope=SANDBOX", writer);
        var entry = ArgumentCaptor.forClass(AuditLogEntry.class);
        verify(auditLog, times(2)).save(entry.capture());
        for (var audited : entry.getAllValues()) {
            assertEquals("alice", audited.getOperatorId());
            assertEquals("alice", audited.getOperatorName());
        }
    }

    private OrderVO order(String state) {
        return new OrderVO(1L, "BOOK-001", "Sample", BigDecimal.ONE, 1, BigDecimal.ONE, state, 0, Instant.now());
    }

    private void assertStatus(int status, String method, String path, String token) throws Exception {
        var response = request(method, path, token);
        assertEquals(status, response.statusCode(), response.body());
    }

    private HttpResponse<String> request(String method, String path, String token) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(10))
                .header("X-User-Id", "untrusted").header("X-User-Name", "untrusted");
        if (token != null) request.header("Authorization", "Bearer " + token);
        if ("POST".equals(method) && !path.contains("/confirm")) {
            request.header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            "{\"sku\":\"BOOK-001\",\"productName\":\"Sample\",\"unitPrice\":1,\"quantity\":1}"));
        } else {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        }
        return HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
