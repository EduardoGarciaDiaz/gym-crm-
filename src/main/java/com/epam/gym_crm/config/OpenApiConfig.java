package com.epam.gym_crm.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/** Documentación Swagger: UI en /swagger-ui.html y especificación en /v3/api-docs. */
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Gym CRM API",
        version = "v1",
        description = "API REST del CRM de un gimnasio. Todas las operaciones salvo el registro y el login "
                + "exigen un token JWT: se obtiene al registrarse o con el login y se envía como 'Authorization: Bearer <token>'."))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
}
