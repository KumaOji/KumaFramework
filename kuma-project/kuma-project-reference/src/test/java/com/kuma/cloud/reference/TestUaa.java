package com.kuma.cloud.reference;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.springframework.test.context.DynamicPropertyRegistry;

/** Each application context validates signed test tokens against its own loopback JWKS. */
final class TestUaa implements DynamicPropertyRegistrar, AutoCloseable {
    private final HttpServer jwks;
    private final RSAKey signingKey;
    final String issuer;

    volatile String nonce;
    volatile boolean revoked;

    TestUaa() throws Exception {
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
        jwks.createContext("/oauth2/token", this::exchange);
        jwks.createContext("/userinfo", exchange -> json(exchange, "{\"sub\":\"alice\"}"));
        jwks.createContext("/oauth2/revoke", exchange -> {
            revoked = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)
                    .contains("token=rotated");
            json(exchange, "{}");
        });
        jwks.start();
        issuer = "http://127.0.0.1:" + jwks.getAddress().getPort();
    }

    @Override
    public void accept(DynamicPropertyRegistry properties) {
        properties.add("reference.oauth2.issuer-uri", () -> issuer);
    }

    private void exchange(HttpExchange exchange) throws IOException {
        String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        boolean refreshing = body.contains("refresh_token=initial");
        if (!("Basic cmVmZXJlbmNlLXdlYjp0ZXN0").equals(exchange.getRequestHeaders().getFirst("Authorization"))
                || (!refreshing && !body.contains("code_verifier="))) {
            exchange.sendResponseHeaders(401, -1);
            exchange.close();
            return;
        }
        try {
            var now = Instant.now();
            var claims = new JWTClaimsSet.Builder().issuer(issuer).audience("reference-web").subject("alice")
                    .issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(300))).claim("nonce", nonce);
            var id = sign(claims.build());
            var token = signedToken(issuer, "reference-web", "alice", now.plusSeconds(300),
                    "reference:orders:read", "reference:scope:main");
            json(exchange, """
                    {"access_token":"%s","id_token":"%s","token_type":"Bearer","expires_in":300,
                     "refresh_token":"%s","scope":"openid profile offline_access"}
                    """.formatted(token, id, refreshing ? "rotated" : "initial"));
        } catch (Exception ex) {
            throw new IOException(ex);
        }
    }

    private static void json(HttpExchange exchange, String json) throws IOException {
        try (exchange) {
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }

    String token(String... authorities) throws Exception {
        return signedToken(issuer, "reference", "alice", Instant.now().plusSeconds(300), authorities);
    }

    String signedToken(String tokenIssuer, String audience, String subject, Instant expiresAt,
            String... authorities) throws Exception {
        var claims = new JWTClaimsSet.Builder().issuer(tokenIssuer).audience(audience)
                .subject(subject).expirationTime(expiresAt == null ? null : Date.from(expiresAt))
                .claim("authorities", List.of(authorities)).build();
        return sign(claims);
    }

    private String sign(JWTClaimsSet claims) throws Exception {
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(signingKey.getKeyID()).build(), claims);
        jwt.sign(new RSASSASigner(signingKey));
        return jwt.serialize();
    }

    @Override
    public void close() {
        jwks.stop(0);
    }
}
