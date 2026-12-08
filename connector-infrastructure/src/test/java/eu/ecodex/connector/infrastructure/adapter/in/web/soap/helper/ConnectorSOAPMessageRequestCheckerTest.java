/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.soap.helper;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.ecodex.connector.SoapMessageSubmitTestFixtures;
import eu.ecodex.connector.domain.transition.DomibusConnectorDocumentAESType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageAttachmentType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageType;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.exception.ConnectorBadRequestException;
import java.util.function.Consumer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ConnectorSOAPMessageRequestChecker")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
class ConnectorSOAPMessageRequestCheckerTest {
    private static DomibusConnectorMessageType message() {
        return SoapMessageSubmitTestFixtures.createBackendToConnectorMessage();
    }

    private static void assertRefused(
        Consumer<DomibusConnectorMessageType> change,
        String expectedMessage) {
        var request = message();
        change.accept(request);

        assertThatThrownBy(() -> ConnectorSOAPMessageRequestChecker.checkBusinessMessage(request))
            .isInstanceOf(ConnectorBadRequestException.class)
            .hasMessageContaining(expectedMessage);
    }

    @Test
    void should_accept_a_complete_message() {
        assertThatCode(() -> ConnectorSOAPMessageRequestChecker.checkBusinessMessage(message()))
            .doesNotThrowAnyException();
    }

    @Test
    void should_refuse_an_empty_request() {
        assertThatThrownBy(() -> ConnectorSOAPMessageRequestChecker.checkRequest(null))
            .isInstanceOf(ConnectorBadRequestException.class)
            .hasMessage("The request is empty");
    }

    @Test
    void should_refuse_a_request_without_message_details() {
        var request = message();
        request.setMessageDetails(null);

        assertThatThrownBy(() -> ConnectorSOAPMessageRequestChecker.checkRequest(request))
            .isInstanceOf(ConnectorBadRequestException.class)
            .hasMessage("The message has no message details");
    }

    @Test
    void should_refuse_details_without_service() {
        assertRefused(request -> request.getMessageDetails().setService(null), "no service");
    }

    @Test
    void should_refuse_details_without_action() {
        assertRefused(request -> request.getMessageDetails().setAction(null), "no action");
    }

    @Test
    void should_refuse_details_without_from_party() {
        assertRefused(request -> request.getMessageDetails().setFromParty(null), "no from party");
    }

    @Test
    void should_refuse_details_without_to_party() {
        assertRefused(request -> request.getMessageDetails().setToParty(null), "no to party");
    }

    @Test
    void should_refuse_a_message_without_content() {
        assertRefused(request -> request.setMessageContent(null), "no message content");
    }

    @Test
    void should_accept_a_message_without_business_document() {
        var request = message();
        request.getMessageContent().setDocument(null);

        assertThatCode(() -> ConnectorSOAPMessageRequestChecker.checkBusinessMessage(request))
            .doesNotThrowAnyException();
    }

    @Test
    void should_refuse_a_message_without_xml_content() {
        assertRefused(
            request -> request.getMessageContent().setXmlContent(null),
            "The message has no business content"
        );
    }

    @Test
    void should_refuse_a_business_document_without_content() {
        assertRefused(
            request -> {
                var document = request.getMessageContent().getDocument();
                document.setAesType(null);
                document.setDocument(null);
            },
            "The business document has no content"
        );
    }

    @Test
    void should_refuse_an_aes_type_without_business_document_content() {
        assertRefused(
            request -> {
                var document = request.getMessageContent().getDocument();
                document.setAesType(DomibusConnectorDocumentAESType.SIGNATURE_BASED);
                document.setDocument(null);
            },
            "The aesType [SIGNATURE_BASED] needs a business document, which has no content"
        );
    }

    @Test
    void should_accept_an_aes_type_given_with_its_business_document() {
        var request = message();
        request.getMessageContent().getDocument()
               .setAesType(DomibusConnectorDocumentAESType.SIGNATURE_BASED);

        assertThatCode(() -> ConnectorSOAPMessageRequestChecker.checkBusinessMessage(request))
            .doesNotThrowAnyException();
    }

    @Test
    void should_refuse_a_business_document_name_which_is_too_long() {
        assertRefused(
            request -> request.getMessageContent().getDocument().setDocumentName("a".repeat(300)),
            "of the business document cannot be used: it is longer than 218 characters"
        );
    }

    @Test
    void should_refuse_a_detached_signature_without_content() {
        assertRefused(
            request -> request.getMessageContent().getDocument().getDetachedSignature()
                              .setDetachedSignature(null),
            "detached signature has no content"
        );
    }

    @Test
    void should_refuse_a_detached_signature_without_mime_type() {
        assertRefused(
            request -> request.getMessageContent().getDocument().getDetachedSignature()
                              .setMimeType(null),
            "detached signature has no mime type"
        );
    }

    @Test
    void should_refuse_an_attachment_name_which_climbs_out_of_the_container() {
        assertRefused(
            request -> request.getMessageAttachments().getFirst().setName("../evil.pdf"),
            "[../evil.pdf] of the attachment cannot be used"
        );
    }

    @Test
    void should_refuse_an_attachment_name_with_a_control_character() {
        assertRefused(
            request -> request.getMessageAttachments().getFirst().setName("an\nnex.pdf"),
            "control character"
        );
    }

    @Test
    void should_refuse_an_attachment_without_content() {
        assertRefused(
            request -> request.getMessageAttachments().getFirst().setAttachment(null),
            "The attachment [Annex.pdf] has no content"
        );
    }

    @Test
    void should_refuse_an_attachment_without_mime_type() {
        assertRefused(
            request -> request.getMessageAttachments().getFirst().setMimeType(" "),
            "The attachment [Annex.pdf] has no mime type"
        );
    }

    @Test
    void should_refuse_an_attachment_without_name() {
        var request = message();
        var unnamed = new DomibusConnectorMessageAttachmentType();
        unnamed.setMimeType("application/pdf");
        request.getMessageAttachments().add(unnamed);

        assertThatThrownBy(() -> ConnectorSOAPMessageRequestChecker.checkBusinessMessage(request))
            .isInstanceOf(ConnectorBadRequestException.class)
            .hasMessageContaining("of the attachment cannot be used: it is blank");
    }
}
