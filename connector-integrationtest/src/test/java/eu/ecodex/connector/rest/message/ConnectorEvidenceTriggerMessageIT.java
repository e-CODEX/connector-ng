/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import eu.ecodex.connector.AbstractBackendPullIntegrationTest;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageRepository;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorEvidenceType;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorMessageEvidence;
import eu.ecodex.connector.fixture.WithFullMessageData;
import eu.ecodex.connector.fixture.WithReferenceData;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice.ErrorResponse;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.ConnectorOutboundMessageDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.message.evidence.ConnectorEvidenceTriggerMessageRequest;
import jakarta.jms.MapMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

@DisplayName("ConnectorEvidenceTriggerMessageIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorEvidenceTriggerMessageIT extends AbstractBackendPullIntegrationTest {
    private static final String URL = "/api/v1/messages/evidence-trigger";

    /** The backend identifier of the gateway-to-backend message of the fixture. */
    private static final String REFERENCED_MESSAGE = "1f30e203-f89c-4568-a076-469c4f8b35a5";
    private static final String REFERENCED_MESSAGE_IDENTIFIER =
        "7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu";

    @Autowired
    private ConnectorMessageRepository messageRepository;

    private ConnectorEvidenceTriggerMessageRequest validRequest() {
        return ConnectorEvidenceTriggerMessageRequest
            .builder()
            .evidenceType(ConnectorEvidenceType.DELIVERY)
            .referenceToMessageIdentifier(REFERENCED_MESSAGE)
            .build();
    }

    @Nested
    @DisplayName("POST (submit an evidence trigger message)")
    class SubmitEvidenceTrigger {
        @Test
        @WithFullMessageData
        void should_return_201_when_the_trigger_is_submitted() {
            apiClient.post()
                     .uri(URL)
                     .headers(asBackend())
                     .contentType(MediaType.APPLICATION_JSON)
                     .body(validRequest())
                     .exchange()
                     .expectStatus().isCreated()
                     .expectBody(ConnectorOutboundMessageDto.class)
                     .value(response -> {
                         assert response != null;
                         assertThat(response.identifier()).isNotBlank();
                     });
        }

        @Test
        @WithFullMessageData
        void should_send_the_evidence_to_the_gateway_when_the_trigger_is_submitted() {
            apiClient.post()
                     .uri(URL)
                     .headers(asBackend())
                     .contentType(MediaType.APPLICATION_JSON)
                     .body(validRequest())
                     .exchange()
                     .expectStatus().isCreated();

            assertThat(receive(queueProperties.gatewaySubmissionQueue()))
                .isInstanceOf(MapMessage.class);
            await().atMost(PROCESSING_TIMEOUT).ignoreExceptions().untilAsserted(() ->
                assertThat(messageRepository.findByIdentifier(REFERENCED_MESSAGE_IDENTIFIER).evidences())
                    .extracting(ConnectorMessageEvidence::type)
                    .contains(ConnectorEvidenceType.DELIVERY));
        }

        @Test
        @WithReferenceData
        void should_return_404_when_the_related_business_message_is_not_found() {
            apiClient.post()
                     .uri(URL)
                     .headers(asBackend())
                     .contentType(MediaType.APPLICATION_JSON)
                     .body(validRequest())
                     .exchange()
                     .expectStatus().is4xxClientError()
                     .expectBody(ErrorResponse.class)
                     .value(response -> {
                         assert response != null;
                         assertThat(response.status()).isEqualTo(404);
                     });
        }

        @Test
        void should_return_400_when_the_payload_is_invalid() {
            apiClient.post()
                     .uri(URL)
                     .headers(asBackend())
                     .contentType(MediaType.APPLICATION_JSON)
                     .body(validRequest().toBuilder().evidenceType(null).build())
                     .exchange()
                     .expectStatus().isBadRequest();
        }
    }
}
