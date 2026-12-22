package com.kuma.boot.security.spring.autoconfigure.cloud;

import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.util.StringUtils;

/** Explicit override, discovered UAA, direct JWKS, then issuer-relative endpoint. */
public final class UaaJwkSetUris {
    private UaaJwkSetUris() {}

    public static String resolve(String override, String serviceName, DiscoveryClient discovery,
            String configuredUri, String issuer) {
        if (StringUtils.hasText(override)) return override;
        if (StringUtils.hasText(serviceName) && discovery != null) {
            var instances = discovery.getInstances(serviceName);
            if (!instances.isEmpty()) {
                var instance = instances.getFirst();
                org.slf4j.LoggerFactory.getLogger(UaaJwkSetUris.class).info(
                        "Resolved UAA JWKS via {} at {}:{}", serviceName, instance.getHost(), instance.getPort());
                return instance.getUri().resolve("/oauth2/jwks").toString();
            }
        }
        if (StringUtils.hasText(configuredUri)) return configuredUri;
        return (issuer.endsWith("/") ? issuer : issuer + "/") + "oauth2/jwks";
    }
}
