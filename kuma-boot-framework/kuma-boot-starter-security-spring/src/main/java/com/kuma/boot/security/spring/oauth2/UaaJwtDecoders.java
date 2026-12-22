package com.kuma.boot.security.spring.oauth2;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.util.Assert;

public final class UaaJwtDecoders {
    private UaaJwtDecoders() {}

    /** Apply application-specific checks before consulting the optional Redis denylist. */
    @SafeVarargs
    public static JwtDecoder create(String jwks, String issuer, Collection<String> audiences,
            RedisTokenDenylist denylist, OAuth2TokenValidator<Jwt>... additional) {
        Assert.hasText(issuer, "UAA issuer is required");
        Assert.notEmpty(audiences, "UAA audience is required");
        var accepted = List.copyOf(audiences);
        var validators = new ArrayList<OAuth2TokenValidator<Jwt>>();
        validators.add(JwtValidators.createDefaultWithIssuer(issuer));
        validators.add(new JwtClaimValidator<List<String>>(JwtClaimNames.AUD,
                values -> values != null && values.stream().anyMatch(accepted::contains)));
        validators.addAll(List.of(additional));
        var claims = new DelegatingOAuth2TokenValidator<>(validators);
        var decoder = NimbusJwtDecoder.withJwkSetUri(jwks).jwsAlgorithm(SignatureAlgorithm.RS256).build();
        decoder.setJwtValidator(jwt -> {
            var result = claims.validate(jwt);
            if (result.hasErrors() || denylist == null || !denylist.isRevoked(jwt)) return result;
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "JWT revoked", null));
        });
        return decoder;
    }
}
