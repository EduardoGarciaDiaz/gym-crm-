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
                + "exigen autenticación HTTP Basic con el username y la contraseña del usuario."))
@SecurityScheme(name = "basicAuth", type = SecuritySchemeType.HTTP, scheme = "basic")
public class OpenApiConfig {
}
