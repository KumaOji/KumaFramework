package com.kuma.cloud.reference;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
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
        jwks.start();
        issuer = "http://127.0.0.1:" + jwks.getAddress().getPort();
    }

    @Override
    public void accept(DynamicPropertyRegistry properties) {
        properties.add("reference.oauth2.issuer-uri", () -> issuer);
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
