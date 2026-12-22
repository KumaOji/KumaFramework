package com.kuma.cloud.reference.config;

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
        assertEquals(override, SecurityConfig.resolveJwks(override, service, discovery, direct, issuer));
        verifyNoInteractions(discovery);
        when(discovery.getInstances(service)).thenReturn(List.of(
                new DefaultServiceInstance("uaa-1", service, "uaa.local", 33336, false)));
        assertEquals("http://uaa.local:33336/oauth2/jwks",
                SecurityConfig.resolveJwks("", service, discovery, direct, issuer));
        when(discovery.getInstances(service)).thenReturn(List.of());
        assertEquals(direct, SecurityConfig.resolveJwks("", service, discovery, direct, issuer));
        assertEquals(issuer + "/oauth2/jwks", SecurityConfig.resolveJwks("", "", null, "", issuer));
    }
}
