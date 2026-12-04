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

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import eu.ecodex.connector.AbstractBackendPullIntegrationTest;
import eu.ecodex.connector.FilePartTestFixtures;
import eu.ecodex.connector.FileTestFixtures;
import eu.ecodex.connector.WithProcessingModeTruststore;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageRepository;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageTransportStepRepository;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessageStatus;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorEvidenceType;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.ConnectorOutboundMessageDto;
import jakarta.jms.MapMessage;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;

@DisplayName("ConnectorOutboundMessageIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorSendOutboundC2CTestMessageIT extends AbstractBackendPullIntegrationTest {
    @Autowired
    private ConnectorMessageRepository messageRepository;
    @Autowired
    private ConnectorMessageTransportStepRepository transportStepRepository;

    @Test
    @WithProcessingModeTruststore
    @WithUsers
    void should_return_201_when_outbound_message_is_submitted() {
        var attachmentId = uploadAttachment();
        var parts = buildOutboundMessageParts(List.of(attachmentId), true);
        var response = postSuccessfulMessage(parts);

        assertThat(response).isNotNull();
    }

    @Test
    @WithProcessingModeTruststore
    @WithUsers
    void should_return_201_when_outbound_message_is_submitted_without_attachment() {
        var parts = buildOutboundMessageParts(null, true);

        var response = postSuccessfulMessage(parts);
        assertThat(response).isNotNull();
    }

    @Test
    @WithProcessingModeTruststore
    @WithUsers
    void should_return_201_when_outbound_message_is_submitted_without_detached_signature() {
        var parts = buildOutboundMessageParts(null, false);

        var response = postSuccessfulMessage(parts);
        assertThat(response).isNotNull();
    }

    @Test
    @WithProcessingModeTruststore
    @WithUsers
    void should_submit_the_test_message_to_the_gateway() {
        var sent = postSuccessfulMessage(buildOutboundMessageParts(null, false));

        assertThat(receive(queueProperties.gatewaySubmissionQueue()))
            .isInstanceOf(MapMessage.class);
        await().atMost(PROCESSING_TIMEOUT).ignoreExceptions().untilAsserted(() -> {
            var message = messageRepository.findByIdentifier(sent.identifier());
            assertThat(message.status()).isEqualTo(ConnectorBusinessMessageStatus.SUBMITTED);
            assertThat(message.evidences()).hasSize(1);
        });
    }

    @Test
    @WithProcessingModeTruststore
    @WithUsers
    void should_deliver_the_evidence_to_the_test_backend_instead_of_a_real_one() {
        var sent = postSuccessfulMessage(buildOutboundMessageParts(null, false));

        await().atMost(PROCESSING_TIMEOUT).ignoreExceptions().untilAsserted(() -> {
            var evidences = messageRepository.findByIdentifier(sent.identifier()).evidences();
            assertThat(evidences).hasSize(1);
            assertThat(evidences.getFirst().type())
                .isEqualTo(ConnectorEvidenceType.SUBMISSION_ACCEPTANCE);
            assertThat(evidences.getFirst().deliveredToLinkPartnerAt()).isNotNull();
        });
        assertThat(transportStepRepository.findReadyToDownloadTransportStepsIds("backend_alice"))
            .isEmpty();
    }

    @Test
    @WithProcessingModeTruststore
    @WithUsers
    void should_return_400_when_the_request_is_invalid() {
        apiClient.post()
                 .uri("/api/v1/admin/messages/outbound/test")
                 .headers(asAdmin())
                 .contentType(MediaType.MULTIPART_FORM_DATA)
                 .body(new LinkedMultiValueMap<>())
                 .exchange()
                 .expectStatus().isBadRequest();
    }

    private LinkedMultiValueMap<String, Object> buildOutboundMessageParts(
        List<String> attachmentIds,
        boolean withDetachedSignature
    ) {
        var parts = new LinkedMultiValueMap<String, Object>();

        parts.add("businessDomainIdentifier", "default_business_domain");
        parts.add(
            "backendMessageIdentifier",
            "56ed1a8f-b089-4615-9ddd-da302a665a11@test_backend_system"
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
                                .uri("/api/v1/admin/messages/outbound/test")
                                .headers(asAdmin())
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
