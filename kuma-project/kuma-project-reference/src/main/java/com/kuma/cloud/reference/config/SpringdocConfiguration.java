package com.kuma.cloud.reference.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

// Keep the controller paths unchanged and omit the shared starter's OAuth2 example.
@Configuration(proxyBeanMethods = false)
@Profile(SecurityConfig.DEMO_PROFILE)
public class SpringdocConfiguration {
    @Bean
    OpenAPI referenceOpenApi() {
        return new OpenAPI().info(new Info().title("Kuma Reference 订单 API").version("1.0"));
    }
}
