// Configures OpenAPI 3.1 metadata and Bearer JWT security scheme for Swagger UI and codegen.
package com.awamoney.api.shared.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures OpenAPI specification metadata for AwaMoney REST endpoints.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI awamoneyOpenApi() {
        final String bearerScheme = "bearerAuth";
        return new OpenAPI()
            .info(new Info()
                .title("AwaMoney API")
                .version("v1")
                .description("Group payment-collection and financial-governance platform API."))
            .addSecurityItem(new SecurityRequirement().addList(bearerScheme))
            .components(new Components().addSecuritySchemes(
                bearerScheme,
                new SecurityScheme()
                    .name(bearerScheme)
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")
            ));
    }
}
