package com.kuma.cloud.reference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.kuma.boot.auditlog.core.AuditLogStore;
import com.kuma.boot.auditlog.model.AuditLogEntry;
import com.kuma.boot.common.model.result.PageResultRecord;
import com.kuma.boot.security.spring.access.expression.Authorize;
import com.kuma.cloud.reference.controller.OrderController;
import com.kuma.cloud.reference.domain.enums.DataScope;
import com.kuma.cloud.reference.domain.vo.OrderVO;
import com.kuma.cloud.reference.service.OrderService;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

@Import(TestUaa.class)
@ActiveProfiles("local")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "kuma.boot.actuator.managedresource.enabled=false")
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

    @AfterAll
    static void stopHttpClient() {
        HTTP.shutdownNow();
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
