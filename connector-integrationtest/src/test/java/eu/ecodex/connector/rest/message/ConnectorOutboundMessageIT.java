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

import eu.ecodex.connector.AbstractJmsIntegrationTest;
import eu.ecodex.connector.FilePartTestFixtures;
import eu.ecodex.connector.FileTestFixtures;
import eu.ecodex.connector.WithProcessingModeTruststore;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageRepository;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageTransportStepRepository;
import eu.ecodex.connector.domain.ConnectorDefaults;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessageStatus;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorEvidenceType;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorMessageEvidence;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.ConnectorOutboundMessageDto;
import jakarta.jms.MapMessage;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;

@DisplayName("ConnectorOutboundMessageIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorOutboundMessageIT extends AbstractJmsIntegrationTest {
    @Autowired
    private ConnectorMessageRepository messageRepository;
    @Autowired
    private ConnectorMessageTransportStepRepository transportStepRepository;

    @Test
    @WithProcessingModeTruststore
    void should_return_201_when_outbound_message_is_submitted() {
        var attachmentId = uploadAttachment();
        var parts = buildOutboundMessageParts(List.of(attachmentId), true);
        var response = postSuccessfulMessage(parts);

        assertThat(response).isNotNull();
    }

    @Test
    @WithProcessingModeTruststore
    void should_return_201_when_outbound_message_is_submitted_without_attachment() {
        var parts = buildOutboundMessageParts(null, true);

        var response = postSuccessfulMessage(parts);
        assertThat(response).isNotNull();
    }

    @Test
    @WithProcessingModeTruststore
    void should_return_201_when_outbound_message_is_submitted_without_detached_signature() {
        var parts = buildOutboundMessageParts(null, false);

        var response = postSuccessfulMessage(parts);
        assertThat(response).isNotNull();
    }

    @Test
    @WithProcessingModeTruststore
    void should_submit_the_message_to_the_gateway_when_a_backend_sends_it() {
        var sent = postSuccessfulMessage(buildOutboundMessageParts(null, false));

        assertThat(receive(queueProperties.gatewaySubmissionQueue())).isInstanceOf(MapMessage.class);
        awaitTheFlowEnd(sent);

        assertThat(messageRepository.findByIdentifier(sent.identifier()).status())
            .isEqualTo(ConnectorBusinessMessageStatus.SUBMITTED);
        var step = transportStepRepository.findByTransportedMessageIdentifier(sent.identifier());
        assertThat(step.linkPartnerName()).isEqualTo(ConnectorDefaults.DEFAULT_GATEWAY_NAME);
        assertThat(step.status()).isEqualTo(ConnectorMessageTransportStatus.SUBMITTED);
    }

    @Test
    @WithProcessingModeTruststore
    void should_submit_the_message_to_the_gateway_only_once() {
        var sent = postSuccessfulMessage(buildOutboundMessageParts(null, false));
        awaitTheFlowEnd(sent);

        assertThat(receive(queueProperties.gatewaySubmissionQueue(), Duration.ofSeconds(1)))
            .isNotNull();
        assertThat(receive(queueProperties.gatewaySubmissionQueue(), Duration.ofSeconds(1)))
            .isNull();
    }

    @Test
    @WithProcessingModeTruststore
    void should_keep_the_submission_acceptance_for_the_backend_to_fetch() {
        var sent = postSuccessfulMessage(buildOutboundMessageParts(null, false));
        awaitTheFlowEnd(sent);

        var evidences = messageRepository.findByIdentifier(sent.identifier()).evidences();

        assertThat(evidences).extracting(ConnectorMessageEvidence::type)
                             .containsExactly(ConnectorEvidenceType.SUBMISSION_ACCEPTANCE);
        assertThat(transportStepRepository.findReadyToDownloadTransportStepsIds("backend_alice"))
            .hasSize(1);
    }

    @Test
    @WithProcessingModeTruststore
    void should_record_the_delivery_when_the_gateway_confirms_the_submission() {
        var sent = postSuccessfulMessage(buildOutboundMessageParts(null, false));
        awaitTheFlowEnd(sent);
        var ebmsIdentifier = transportStepRepository
            .findByTransportedMessageIdentifier(sent.identifier()).remoteSystemIdentifier();

        replyAsTheGateway(ebmsIdentifier);

        await().atMost(PROCESSING_TIMEOUT).untilAsserted(() -> assertThat(
            transportStepRepository.findByTransportedMessageIdentifier(sent.identifier()).status()
        ).isEqualTo(ConnectorMessageTransportStatus.DELIVERED));
        var message = messageRepository.findByIdentifier(sent.identifier());
        assertThat(message.deliveredToLinkPartnerAt()).isNotNull();
        // an outbound message is only delivered to its recipient, not to the gateway
        assertThat(message.status()).isEqualTo(ConnectorBusinessMessageStatus.SUBMITTED);
    }

    /**
     * Waits for the end of the flow: the message is submitted and the backend can fetch the
     * evidence of its submission. Nothing is left to be processed behind the back of the test.
     */
    private void awaitTheFlowEnd(ConnectorOutboundMessageDto sent) {
        await().atMost(PROCESSING_TIMEOUT).ignoreExceptions().untilAsserted(() -> {
            assertThat(messageRepository.findByIdentifier(sent.identifier()).status())
                .isEqualTo(ConnectorBusinessMessageStatus.SUBMITTED);
            assertThat(transportStepRepository.findReadyToDownloadTransportStepsIds(
                "backend_alice")).isNotEmpty();
        });
    }

    private void replyAsTheGateway(String ebmsIdentifier) {
        jmsTemplate.send(queueProperties.gatewaySubmissionReplyQueue(), session -> {
            var reply = session.createMapMessage();
            reply.setStringProperty("messageId", ebmsIdentifier);
            return reply;
        });
    }

    private LinkedMultiValueMap<String, Object> buildOutboundMessageParts(
        List<String> attachmentIds,
        boolean withDetachedSignature
    ) {
        var parts = new LinkedMultiValueMap<String, Object>();

        parts.add("businessDomainIdentifier", "default_business_domain");
        parts.add(
            "backendMessageIdentifier",
            "56ed1a8f-b089-4615-9ddd-da302a665a11@backend_system"
        );

        parts.add(
            "businessContent.xmlContent",
            FilePartTestFixtures.filePart(
                "Form_A.xml",
                FileTestFixtures.readAsBytes("raw/Form_A.xml"),
                MediaType.APPLICATION_XML
            )
        );

        parts.add(
            "businessContent.businessDocument.document",
            FilePartTestFixtures.filePart(
                "test-pdf.pdf",
                FileTestFixtures.readAsBytes("raw/test-pdf.pdf"),
                MediaType.APPLICATION_PDF
            )
        );

        parts.add(
            "businessContent.businessDocument.aesType",
            "SIGNATURE_BASED"
        );

        // detached signature (optional)
        if (withDetachedSignature) {
            parts.add(
                "businessContent.businessDocument.detachedSignature.signature",
                FilePartTestFixtures.filePart(
                    "DetachedNonSigned.xml",
                    FileTestFixtures.readAsBytes("raw/signature/DetachedNonSigned.xml"),
                    MediaType.APPLICATION_XML
                )
            );
            parts.add(
                "businessContent.businessDocument.detachedSignature.mimeType",
                "XML"
            );
        }

        // AS4 properties
        parts.add(
            "as4Properties.conversationIdentifier",
            "e6a173ec-de21-46dc-8a19-63a6cb74915d"
        );
        parts.add("as4Properties.originalSender", "alice");
        parts.add("as4Properties.finalRecipient", "bob");
        parts.add("as4Properties.service.name", "Connector-TEST");
        parts.add("as4Properties.service.type", "urn:e-codex:services:");
        parts.add("as4Properties.action.name", "ConTest_Form");
        parts.add("as4Properties.fromParty.identifier", "BL");
        parts.add(
            "as4Properties.fromParty.identifierType",
            "urn:oasis:names:tc:ebcore:partyid-type:ecodex"
        );
        parts.add("as4Properties.fromParty.role", "GW");
        parts.add("as4Properties.toParty.identifier", "RE");
        parts.add(
            "as4Properties.toParty.identifierType",
            "urn:oasis:names:tc:ebcore:partyid-type:ecodex"
        );
        parts.add("as4Properties.toParty.role", "GW");

        // optional attachments list
        if (attachmentIds != null) {
            attachmentIds.forEach(id -> parts.add("attachments", id));
        }

        return parts;
    }

    private ConnectorOutboundMessageDto postSuccessfulMessage(LinkedMultiValueMap<String, Object> body) {
        var response = apiClient.post()
                                .uri("/api/v1/messages/outbound")
                                .headers(asBackend())
                                .contentType(MediaType.MULTIPART_FORM_DATA)
                                .body(body)
                                .exchange()
                                .expectStatus().isCreated()
                                .returnResult(ConnectorOutboundMessageDto.class);

        return response.getResponseBody();
    }

    private String uploadAttachment() {
        var parts = produceAttachmentPart(10);
        var identifiers = apiClient.post()
                                   .uri("/api/v1/attachments/upload")
                                   .headers(asBackend())
                                   .contentType(
                                       MediaType.MULTIPART_FORM_DATA)
                                   .body(parts)
                                   .exchange()
                                   .expectStatus().isCreated()
                                   .returnResult(String[].class)
                                   .getResponseBody();

        assert identifiers != null;
        return identifiers[0];
    }
}
