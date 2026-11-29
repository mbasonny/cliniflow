package com.cliniflow.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Documente l'API et ajoute le bouton « Authorize » dans Swagger UI pour coller un jeton. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI cliniflowOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CliniFlow API")
                        .version("0.1.0")
                        .description("Patients, rendez-vous, triage et consultation téléphonique"))
                .components(new Components().addSecuritySchemes("jeton",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("jeton"));
    }
}
