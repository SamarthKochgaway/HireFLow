package com.example.HireFlow.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * Swagger UI at /swagger-ui.html.
 * The "Authorize" button takes a JWT (from /auth/login) and sends it as
 * "Authorization: Bearer <token>" on every request made from the docs page.
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "HireFlow API",
                version = "1.0",
                description = "Job application tracker: JWT auth, per-user applications, status workflow, notes and stats"
        ),
        security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT"
)
public class OpenApiConfig {
}
