/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.admin.message;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.domain.model.message.ConnectorMessageDirection;
import eu.ecodex.connector.fixture.WithFullMessageData;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.message.ConnectorMessageDetailDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;

@DisplayName("ConnectorRetrieveMessageIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorRetrieveMessageIT extends AbstractIntegrationTest {

    @Test
    @WithFullMessageData
    @WithUsers
    void should_retrieve_connector_message() {
        var messageId = "fd2f35e0-1981-4d21-b718-10a802e884b0@connector.ecodex.eu";
        apiClient
            .get()
            .uri(buildUrl(messageId))
            .headers(asAdmin())
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(new ParameterizedTypeReference<ConnectorMessageDetailDto>() {
            })
            .value(result -> {
                assertThat(result).isNotNull();
                assert result != null;
                assertThat(result.identifier()).isNotNull();
                assertThat(result.identifier()).isEqualTo(messageId);
                assertThat(result.direction()).isEqualTo(
                    ConnectorMessageDirection.BACKEND_TO_GATEWAY);
                assertThat(!result
                    .attachments()
                    .isEmpty()).isTrue();
                assertThat(!result
                    .evidences()
                    .isEmpty()).isTrue();
                assertThat(result.errors()).isEmpty();
            });
    }

    @Test
    @WithUsers
    void should_return_404_when_retrieving_non_existing_connector_message() {
        var messageId = "5410e2a3-be9a-4598-99b3-21846233c67e@connector.ecodex.eu";
        apiClient
            .get()
            .uri(buildUrl(messageId))
            .headers(asAdmin())
            .exchange()
            .expectStatus()
            .isNotFound();
    }

    private String buildUrl(String identifier) {
        return "/api/v1/admin/messages/" + identifier;
    }
}
