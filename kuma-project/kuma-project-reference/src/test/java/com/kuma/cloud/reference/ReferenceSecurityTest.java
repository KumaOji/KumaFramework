package com.kuma.cloud.reference;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.kuma.cloud.reference.domain.enums.DataScope;
import com.kuma.cloud.reference.domain.vo.OrderVO;
import com.kuma.cloud.reference.service.OrderService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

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
    private static HttpServer jwks;
    private static RSAKey signingKey;
    private static String issuer;

    @LocalServerPort int port;
    @MockitoBean OrderService orders;
    @MockitoBean AuditLogStore auditLog;

    @DynamicPropertySource
    static void uaaProperties(DynamicPropertyRegistry properties) throws Exception {
        signingKey = new RSAKeyGenerator(2048).keyID("reference-test").generate();
        jwks = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        byte[] keys = new JWKSet(signingKey.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
        jwks.createContext("/oauth2/jwks", exchange -> {
            try (exchange) {
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, keys.length);
                exchange.getResponseBody().write(keys);
            }
        });
        jwks.start();
        issuer = "http://127.0.0.1:" + jwks.getAddress().getPort();
        properties.add("reference.security.issuer-uri", () -> issuer);
    }

    @AfterAll
    static void stopJwks() {
        HTTP.shutdownNow();
        if (jwks != null) jwks.stop(0);
    }

    @Test
    void rejectsAnonymousOrdersAndMetricsButAllowsHealth() throws Exception {
        var response = request("GET", ORDERS, null);
        assertEquals(401, response.statusCode(), response.body());
        assertTrue(response.headers().firstValue("WWW-Authenticate").orElseThrow().startsWith("Bearer"));
        assertStatus(401, "POST", ORDERS, null);
        assertStatus(401, "GET", "/actuator/prometheus", null);
        assertStatus(401, "GET", "/swagger-ui/index.html", null);
        assertStatus(403, "GET", "/v3/api-docs", token(READ, MAIN));
        assertStatus(403, "GET", "/actuator/prometheus", token(READ, MAIN));
        assertStatus(200, "GET", "/actuator/prometheus", token("reference:metrics:read"));
        assertStatus(200, "GET", "/actuator/health", null);
        verifyNoInteractions(orders);
    }

    @Test
    void validatesIssuerAudienceExpirationAndSubject() throws Exception {
        Instant future = Instant.now().plusSeconds(300);
        assertStatus(401, "GET", ORDERS, signedToken(issuer + "/other", "reference", "alice", future, READ, MAIN));
        assertStatus(401, "GET", ORDERS, signedToken(issuer, "blog", "alice", future, READ, MAIN));
        assertStatus(401, "GET", ORDERS,
                signedToken(issuer, "reference", "alice", Instant.now().minusSeconds(300), READ, MAIN));
        assertStatus(401, "GET", ORDERS, signedToken(issuer, "reference", "alice", null, READ, MAIN));
        assertStatus(401, "GET", ORDERS, signedToken(issuer, "reference", null, future, READ, MAIN));
        verifyNoInteractions(orders);
    }

    @Test
    void checksDataScopeBeforeAsyncReadsAndSeparatesReadAndWrite() throws Exception {
        String reader = token(READ, MAIN);
        assertStatus(403, "GET", ORDERS + "?scope=SANDBOX", reader);
        assertStatus(403, "GET", ORDERS + "/1?scope=SANDBOX", reader);
        assertStatus(403, "POST", ORDERS, reader);
        assertStatus(403, "POST", ORDERS + "?scope=SANDBOX", token(WRITE, MAIN));
        assertStatus(403, "POST", ORDERS + "/1/confirm?scope=SANDBOX", token(WRITE, MAIN));
        assertStatus(403, "GET", ORDERS + "/1", token(WRITE, MAIN));
        assertStatus(403, "GET", ORDERS + "/1", token(READ, SANDBOX));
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
        String writer = token(WRITE, SANDBOX);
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

    private String token(String... authorities) throws Exception {
        return signedToken(issuer, "reference", "alice", Instant.now().plusSeconds(300), authorities);
    }

    private String signedToken(String tokenIssuer, String audience, String subject, Instant expiresAt,
            String... authorities) throws Exception {
        var claims = new JWTClaimsSet.Builder().issuer(tokenIssuer).audience(audience)
                .subject(subject).expirationTime(expiresAt == null ? null : Date.from(expiresAt))
                .claim("authorities", List.of(authorities)).build();
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(signingKey.getKeyID()).build(), claims);
        jwt.sign(new RSASSASigner(signingKey));
        return jwt.serialize();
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
