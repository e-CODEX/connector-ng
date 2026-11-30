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
import eu.ecodex.connector.FilePartTestFixtures;
import eu.ecodex.connector.FileTestFixtures;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.ConnectorOutboundMessageDto;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.util.LinkedMultiValueMap;

@DisplayName("ConnectorOutboundMessageIT REST")
@Sql(
    statements = "DELETE FROM connector_business_domains WHERE id > 0",
    executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS
)
public class ConnectorSendOutboundC2CTestMessageIT extends AbstractIntegrationTest {
    @Autowired
    private RestTestClient apiClient;

    @AfterEach
    void cleanUp() {
        cleanDb();
    }

    @Test
    @WithReferenceData
    void should_return_201_when_outbound_message_is_submitted() {
        var attachmentId = uploadAttachment();
        var parts = buildOutboundMessageParts(List.of(attachmentId), true);
        var response = postSuccessfulMessage(parts);

        assertThat(response).isNotNull();
    }

    @Test
    @WithReferenceData
    void should_return_201_when_outbound_message_is_submitted_without_attachment() {
        var parts = buildOutboundMessageParts(null, true);

        var response = postSuccessfulMessage(parts);
        assertThat(response).isNotNull();
    }

    @Test
    @WithReferenceData
    void should_return_201_when_outbound_message_is_submitted_without_detached_signature() {
        var parts = buildOutboundMessageParts(null, false);

        var response = postSuccessfulMessage(parts);
        assertThat(response).isNotNull();
    }

    @Test
    @WithReferenceData
    void should_return_400_when_the_request_is_invalid() {
        apiClient.post()
                 .uri("/api/v1/admin/messages/outbound/test")
                 .header(HttpHeaders.AUTHORIZATION, "Bearer " + generateDefaultAdminToken())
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
                                .header(HttpHeaders.AUTHORIZATION, "Bearer " + generateDefaultAdminToken())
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
                                   .header(API_KEY_HEADER, API_KEY)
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

    /**
     * Reference data (business domain, processing mode, party, service, action).
     */
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @Sql({
        "classpath:sql/business-domain.sql",
        "classpath:sql/processing-mode.sql",
        "classpath:sql/processing-mode-truststores.sql",
        "classpath:sql/processing-mode-party.sql",
        "classpath:sql/processing-mode-service.sql",
        "classpath:sql/processing-mode-action.sql",
        "classpath:sql/user.sql",
    })
    private @interface WithReferenceData {
    }
}
