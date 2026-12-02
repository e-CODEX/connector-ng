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

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.WithTransportSteps;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.transport.ConnectorMessageTransportStepDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;

@DisplayName("ConnectorRetrieveMessageTransportStepsIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorRetrieveMessageTransportStepsIT extends AbstractIntegrationTest {

    @Test
    @WithTransportSteps
    @WithUsers
    void should_retrieve_transport_steps_for_connector_message() {
        var messageId = "7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu";
        apiClient.get()
            .uri(buildUrl(messageId))
            .headers(asAdmin())
            .exchange()
            .expectStatus().isOk()
            .expectBody(new ParameterizedTypeReference<ConnectorMessageTransportStepDto>() {
            })
            .value(step -> {
                assertThat(step).isNotNull();
                assert step != null;
                assertThat(step.identifier()).isNotNull();
                assertThat(step.transportedMessageIdentifier()).isEqualTo(messageId);
                assertThat(step.numberOfAttempts()).isEqualTo(1);
                assertThat(step.status()).isEqualTo("SUBMITTED");
                assertThat(step.messageType()).isEqualTo("BUSINESS");
            });
    }

    @Test
    @WithUsers
    void should_return_404_when_retrieving_transport_steps_for_non_existing_connector_message() {
        var messageId = "5410e2a3-be9a-4598-99b3-21846233c67e@connector.ecodex.eu";
        apiClient.get()
            .uri(buildUrl(messageId))
            .headers(asAdmin())
            .exchange()
            .expectStatus().isNotFound();
    }

    private String buildUrl(String identifier) {
        return "/api/v1/admin/messages/%s/transport-steps".formatted(identifier);
    }
}
