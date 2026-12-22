package com.kuma.cloud.reference.config;

import com.kuma.boot.security.spring.autoconfigure.cloud.UaaJwkSetUris;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class UaaDiscoveryTest {
    @Test
    void selectsOverrideThenDiscoveryThenDirectJwks() {
        var discovery = mock(DiscoveryClient.class);
        String service = "kuma-cloud-uaa";
        String direct = "http://localhost:33336/oauth2/jwks";
        String override = "https://internal.example/jwks";
        String issuer = "https://public.example/uaa";
        assertEquals(override, UaaJwkSetUris.resolve(override, service, discovery, direct, issuer));
        verifyNoInteractions(discovery);
        when(discovery.getInstances(service)).thenReturn(List.of(
                new DefaultServiceInstance("uaa-1", service, "uaa.local", 33336, false)));
        assertEquals("http://uaa.local:33336/oauth2/jwks",
                UaaJwkSetUris.resolve("", service, discovery, direct, issuer));
        when(discovery.getInstances(service)).thenReturn(List.of());
        assertEquals(direct, UaaJwkSetUris.resolve("", service, discovery, direct, issuer));
        assertEquals(issuer + "/oauth2/jwks", UaaJwkSetUris.resolve("", "", null, "", issuer));
    }
}
