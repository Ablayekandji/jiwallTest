package com.example.jiwalltest.shared.config;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Jeton JWT obtenu via POST /api/auth/login. Coller le token sans le préfixe Bearer."
)
public class OpenApiConfiguration {

    @Bean
    public OpenAPI jiwallOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Jiwall - Suivi des observations")
                        .version("1.0.0")
                        .description(
                                "API de suivi des observations de chantier : authentification JWT, "
                                        + "ingestion des observations, structuration IA et gestion des problèmes."
                        ));
    }
}
