package com.flightmanagement.api.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerSecurityConfig {
    @Bean
    OpenApiCustomizer flightBearerSecurity() {
        return api -> {
            if (api.getComponents() == null) api.setComponents(new Components());
            api.getComponents().addSecuritySchemes("adminBearer", new SecurityScheme()
                    .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"));
            if (api.getPaths() == null) return;
            api.getPaths().forEach((path, item) -> {
                if (!path.startsWith("/api/") || path.equals("/api/auth/login")) return;
                item.readOperationsMap().forEach((method, operation) -> {
                    if (method == PathItem.HttpMethod.POST || method == PathItem.HttpMethod.PUT ||
                        method == PathItem.HttpMethod.DELETE || method == PathItem.HttpMethod.PATCH) {
                        operation.addSecurityItem(new SecurityRequirement().addList("adminBearer"));
                    }
                });
            });
        };
    }
}
