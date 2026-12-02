/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.admin.transport;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.WithTransportSteps;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.message.ConnectorMessageDetailDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;

@DisplayName("ConnectorRetrieveTransportStepByTransportIdIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorRetrieveTransportStepByTransportIdIT extends AbstractIntegrationTest {
    private static final String URL = "/api/v1/admin/transport-steps/%s/message";

    @Test
    @WithTransportSteps
    @WithUsers
    void should_retrieve_transport_step() {
        var transportIdentifier = "8af8af19-839a-4594-a19d-40d67868474c@connector.ecodex.eu_backend_alice";
        var messageIdentifier = "7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu";

        apiClient
            .get()
            .uri(URL.formatted(transportIdentifier))
            .headers(asAdmin())
            .exchange()
            .expectStatus()
            .isOk()
            .expectBody(new ParameterizedTypeReference<ConnectorMessageDetailDto>() {
            })
            .value(message -> {
                assertThat(message).isNotNull();
                assert message != null;
                assertThat(message.identifier()).isEqualTo(messageIdentifier);
                assertThat(message.isBusiness()).isTrue();
            });
    }

    @Test
    @WithUsers
    void should_return_404_when_retrieving_non_existing_transport_step() {
        var transportIdentifier = "unknown";
        apiClient
            .get()
            .uri(URL.formatted(transportIdentifier))
            .headers(asAdmin())
            .exchange()
            .expectStatus()
            .isNotFound();
    }
}
