package com.kuma.cloud.reference.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Keep the controller paths unchanged and omit the shared starter's OAuth2 example.
@Configuration(proxyBeanMethods = false)
public class SpringdocConfiguration {
    @Bean
    OpenAPI referenceOpenApi() {
        var bearer = new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT");
        return new OpenAPI().components(new Components().addSecuritySchemes("uaa", bearer))
                .addSecurityItem(new SecurityRequirement().addList("uaa"))
                .info(new Info().title("Kuma Reference 订单 API").version("1.0"));
    }
}
