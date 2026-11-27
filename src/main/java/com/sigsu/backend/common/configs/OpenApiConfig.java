package com.sigsu.backend.common.configs;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BEARER_AUTH = "bearerAuth";

    @Bean
    public OpenAPI sigsuOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("SIGSU")
                        .description("""
                                API del sistema de gestión de solicitudes. Las políticas de plazos y los calendarios                                 de feriados son versiones inmutables: cada solicitud conserva la versión con la que                                 se registró. El registro público siempre crea una cuenta con rol SOLICITANTE. Un                                 alta con el mismo título y ubicación de una solicitud activa del mismo solicitante                                 responde 409 con codigo, solicitudExistenteId y solicitudExistenteCodigo. En los                                 indicadores de satisfacción, calificacionPromedio es null cuando no hay                                 calificaciones y porcentajeParticipacion es null cuando no hay solicitudes                                 atendidas; en ambos casos el valor numerico cero significa que hay datos y el                                 conteo es cero.""")
                        .version("1.2"))
                .components(new Components().addSecuritySchemes(BEARER_AUTH, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_AUTH));
    }
}
