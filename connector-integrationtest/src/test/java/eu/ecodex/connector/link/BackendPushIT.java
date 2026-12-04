/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.link;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import eu.ecodex.connector.AbstractBackendPushIntegrationTest;
import eu.ecodex.connector.FileTestFixtures;
import eu.ecodex.connector.OutboundMessageParts;
import eu.ecodex.connector.WithProcessingModeTruststore;
import eu.ecodex.connector.WithTransportSteps;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageRepository;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageTransportStepRepository;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessageStatus;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.ConnectorOutboundMessageDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/**
 * The connector pushes its messages to a backend link partner, which is the backend for frontend
 * of the admin console running in a container: the web service call is signed and encrypted as in production.
 */
@DisplayName("Backend push")
@WithoutDefaultBusinessDomain
public class BackendPushIT extends AbstractBackendPushIntegrationTest {
    private static final String STEP =
        "b0f19c4c-ac3e-438c-9951-8e3a5211fed4@connector.ecodex.eu_backend_alice";

    @Autowired
    private ConnectorMessageRepository messageRepository;
    @Autowired
    private ConnectorMessageTransportStepRepository transportStepRepository;

    @Test
    @WithTransportSteps
    @WithUsers
    void should_deliver_a_message_to_the_backend_when_its_transport_step_is_retried() {
        storeContentOfTheMessage();
        storeEvidenceTransportedWithTheMessage();

        apiClient.post()
                 .uri("/api/v1/admin/transport-steps/{id}/retry", STEP)
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().isOk();

        await().atMost(PROCESSING_TIMEOUT).ignoreExceptions().untilAsserted(() -> {
            assertThat(transportStepRepository.findByIdentifier(STEP).status())
                .isEqualTo(ConnectorMessageTransportStatus.DELIVERED);
            assertThat(BACKEND.getLogs())
                .contains("EBMS ID: 6e6280d9-62ff-46c8-8b1d-d6ac78ccbd28@connector.ecodex.eu");
        });
    }

    @Test
    @WithProcessingModeTruststore
    void should_deliver_the_evidence_of_a_submission_to_the_backend() {
        var sent = postOutboundMessage();

        await().atMost(PROCESSING_TIMEOUT).ignoreExceptions().untilAsserted(() -> {
            assertThat(messageRepository.findByIdentifier(sent.identifier()).status())
                .isEqualTo(ConnectorBusinessMessageStatus.SUBMITTED);
            assertThat(jdbcTemplate.queryForList(
                "SELECT status FROM connector_message_transport_steps "
                    + "WHERE link_partner_name = 'backend_alice'", String.class
            )).containsExactly("DELIVERED");
            assertThat(messageRepository.findByIdentifier(sent.identifier()).evidences())
                .singleElement()
                .satisfies(evidence -> assertThat(evidence.deliveredToLinkPartnerAt())
                    .isNotNull());
        });
    }

    private ConnectorOutboundMessageDto postOutboundMessage() {
        return apiClient.post()
                        .uri("/api/v1/messages/outbound")
                        .headers(asBackend())
                        .contentType(MediaType.MULTIPART_FORM_DATA)
                        .body(OutboundMessageParts.build(null, false))
                        .exchange()
                        .expectStatus().isCreated()
                        .returnResult(ConnectorOutboundMessageDto.class)
                        .getResponseBody();
    }

    /**
     * Stores in the bucket what the message of the transport step refers to: its attachments,
     * and its business content, which the delivery reads to send them to the backend.
     */
    private void storeContentOfTheMessage() {
        jdbcTemplate.queryForList("SELECT identifier FROM connector_message_attachments", String.class)
                    .forEach(key -> storeAttachment(key, new byte[] {1, 2, 3}));
        storeContent("$.businessContent.xmlContent.identifier", "raw/Form_A.xml");
        storeContent(
            "$.businessContent.businessDocument.content.identifier", "raw/test-pdf.pdf"
        );
    }

    /**
     * The message of the transport step carries an evidence which the fixtures do not have: the
     * evidence of a delivered message is marked as delivered too, so it has to exist.
     */
    private void storeEvidenceTransportedWithTheMessage() {
        jdbcTemplate.update(
            "INSERT INTO connector_message_evidences "
                + "(uuid, type, content, created_at, updated_at, message_id) "
                + "VALUES ('a2b2735e-de2a-4362-bbb0-01de7002e622', 'SUBMISSION_ACCEPTANCE', "
                + "'<evidence/>', now(), now(), "
                + "(SELECT id FROM connector_messages WHERE identifier = ?))",
            "7a169fa8-1f0d-4a2c-aade-796b0b02fe58@connector.ecodex.eu"
        );
    }

    private void storeContent(String jsonPath, String resource) {
        var key = jdbcTemplate.queryForObject(
            "SELECT JSON_UNQUOTE(JSON_EXTRACT(transported_message, ?)) "
                + "FROM connector_message_transport_steps WHERE identifier = ?",
            String.class, jsonPath, STEP
        );
        storeAttachment(key, FileTestFixtures.readAsBytes(resource));
    }
}
