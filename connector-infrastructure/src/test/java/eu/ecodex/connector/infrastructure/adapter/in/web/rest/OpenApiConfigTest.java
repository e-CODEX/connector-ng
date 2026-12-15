/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("OpenApiConfig")
public class OpenApiConfigTest {
    private final OpenApiConfig config = new OpenApiConfig();

    private OpenAPI documentationOf(String path) {
        var openApi = new OpenAPI().paths(new Paths());
        openApi.getPaths().addPathItem(path, new PathItem().get(new Operation()));
        config.backendSecurityCustomizer().customise(openApi);
        return openApi;
    }

    private List<String> securityOf(OpenAPI openApi, String path) {
        var security = openApi.getPaths().get(path).getGet().getSecurity();
        return security == null
            ? List.of()
            : security.stream().map(SecurityRequirement::keySet).flatMap(Set::stream)
                      .toList();
    }

    @Test
    void should_declare_the_api_key_scheme_in_the_x_api_key_header() {
        var scheme = config.customOpenAPI().getComponents().getSecuritySchemes()
                           .get("apiKeyAuth");

        assertThat(scheme.getType()).isEqualTo(SecurityScheme.Type.APIKEY);
        assertThat(scheme.getIn()).isEqualTo(SecurityScheme.In.HEADER);
        assertThat(scheme.getName()).isEqualTo("X-Api-Key");
    }

    @Test
    void should_keep_the_bearer_scheme() {
        assertThat(config.customOpenAPI().getComponents().getSecuritySchemes())
            .containsKeys("bearerAuth", "apiKeyAuth");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/v1/messages/outbound",
        "/api/v1/messages/evidence-trigger",
        "/api/v1/transport-steps/pending",
        "/api/v1/transport-steps/{identifier}/acknowledge"
    })
    void should_require_the_api_key_alone_on_the_backend_endpoints(String path) {
        assertThat(securityOf(documentationOf(path), path)).containsExactly("apiKeyAuth");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/v1/attachments/upload",
        "/api/v1/evidences/{uuid}/download",
        "/api/v1/attachments/{identifier}/download",
        "/api/v1/processing-modes/{identifier}/services",
        "/api/v1/processing-modes/{identifier}/actions",
        "/api/v1/processing-modes/{identifier}/parties",
        "/api/v1/link-partners"
    })
    void should_accept_the_api_key_or_a_jwt_on_the_shared_endpoints(String path) {
        assertThat(securityOf(documentationOf(path), path))
            .containsExactlyInAnyOrder("apiKeyAuth", "bearerAuth");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/auth/login", "/api/v1/messages/{identifier}"})
    void should_not_add_security_to_the_other_endpoints(String path) {
        assertThat(securityOf(documentationOf(path), path)).isEmpty();
    }
}
