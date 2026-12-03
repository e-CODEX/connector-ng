/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.restapi.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenApiConfig class for configuring the OpenAPI documentation.
 */
@Configuration
@SuppressWarnings("checkstyle:MissingJavadocMethod")
public class OpenApiConfig {
    private static final String API_KEY_AUTH = "apiKeyAuth";

    /**
     * The endpoints a backend calls with its API key only, see
     * {@code WebSecurityConfiguration#backendFilterChain}.
     */
    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("e-CODEX Connector")
                .version("1.0.0")
                .description("Open API documentation for e-CODEX Connector."))
            .components(new Components()
                .addSecuritySchemes(
                    API_KEY_AUTH,
                    new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY)
                        .in(SecurityScheme.In.HEADER)
                        .name("X-Api-Key")
                        .description("API key of the backend link partner.")
                )
            );
    }
}
