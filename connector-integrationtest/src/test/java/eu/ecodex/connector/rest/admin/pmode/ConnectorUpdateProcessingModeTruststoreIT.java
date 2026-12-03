/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.admin.pmode;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.FilePartTestFixtures;
import eu.ecodex.connector.FileTestFixtures;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.fixture.WithBusinessDomain;
import eu.ecodex.connector.fixture.WithProcessingModeData;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.pmode.ConnectorProcessingModeTruststoreDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

@DisplayName("ConnectorUpdateProcessingModeTruststoreIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorUpdateProcessingModeTruststoreIT extends AbstractIntegrationTest {
    private static final String URL = "/api/v1/admin/processing-modes/%s/truststore";

    @Test
    @WithProcessingModeData
    @WithUsers
    void should_update_processing_mode_truststore() {
        var parts = creationParts();

        apiClient.patch()
                 .uri(URL.formatted("4f10aed9-2e5f-4780-87f7-5fe1070d5ccf"))
                 .headers(asAdmin())
                 .contentType(MediaType.MULTIPART_FORM_DATA)
                 .body(parts)
                 .exchange()
                 .expectStatus().isOk()
                 .expectBody(new ParameterizedTypeReference<ConnectorProcessingModeTruststoreDto>() {
                 })
                 .value(truststoreDto -> {
                     assertThat(truststoreDto).isNotNull();
                     assert truststoreDto != null;
                     assertThat(truststoreDto.filename()).isNotEmpty();
                     assertThat(truststoreDto.password()).isNotEmpty();
                     assertThat(truststoreDto.type()).isNotNull();
                     assertThat(truststoreDto.certificateInfo()).hasSizeGreaterThan(0);
                 });
    }

    @Test
    @WithBusinessDomain
    @WithUsers
    void should_failed_when_pmode_does_not_exist() {
        var parts = creationParts();

        apiClient.patch()
                 .uri(URL.formatted("unknown-identifier"))
                 .headers(asAdmin())
                 .contentType(MediaType.MULTIPART_FORM_DATA)
                 .body(parts)
                 .exchange()
                 .expectStatus().isNotFound();
    }

    @Test
    @WithBusinessDomain
    @WithUsers
    void should_failed_when_not_authenticated() {
        var parts = creationParts();

        apiClient.patch()
                 .uri(URL.formatted("unknown-identifier"))
                 .contentType(MediaType.MULTIPART_FORM_DATA)
                 .body(parts)
                 .exchange()
                 .expectStatus().is4xxClientError();
    }

    private MultiValueMap<String, Object> creationParts() {
        var parts = new LinkedMultiValueMap<String, Object>();

        parts.add(
            "truststoreFile",
            FilePartTestFixtures.filePart(
                "truststore.jks",
                FileTestFixtures.readAsBytes("pmode/truststore.jks"),
                MediaType.APPLICATION_OCTET_STREAM
            )
        );

        parts.add("password", "12345");

        return parts;
    }
}
