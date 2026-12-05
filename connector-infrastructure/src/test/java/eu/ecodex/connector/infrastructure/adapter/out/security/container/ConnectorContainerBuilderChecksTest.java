/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.security.container;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.FileTestFixtures;
import eu.ecodex.connector.application.port.spi.ConnectorFileStorageProvider;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageAttachmentRepository;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorAttachmentType;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorMessageAttachment;
import eu.ecodex.connector.infrastructure.adapter.out.security.BaseContainerTest;
import eu.ecodex.connector.infrastructure.adapter.out.security.exception.ConnectorContainerException;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import eu.ecodex.connector.message.ConnectorMessageDocumentTestFixtures;
import eu.ecodex.connector.message.MessageAttachmentTestFixtures;
import eu.ecodex.connector.message.MessageContentTestFixtures;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@DisplayName("ConnectorContainerBuilder checks")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
class ConnectorContainerBuilderChecksTest extends BaseContainerTest {
    @Autowired
    private ConnectorContainerBuilder builder;
    @MockitoBean
    private ConnectorFileStorageProvider fileStorageProvider;
    @MockitoBean
    private ConnectorMessageAttachmentRepository attachmentRepository;

    @BeforeEach
    void setUp() {
        when(fileStorageProvider.findByIdentifier(any()))
            .thenReturn(FileTestFixtures.readAsBytes("raw/document/NonSigned.pdf"));
    }

    private ConnectorBusinessMessage message() {
        return message(MessageAttachmentTestFixtures.createBusinessDocumentAttachment());
    }

    private ConnectorBusinessMessage message(ConnectorMessageAttachment businessDocument) {
        return BusinessMessageTestFixtures
            .createOutboundMessage()
            .toBuilder()
            .businessContent(
                MessageContentTestFixtures
                    .createContent()
                    .toBuilder()
                    .xmlContent(MessageAttachmentTestFixtures.createBusinessContentAttachment())
                    .businessDocument(
                        ConnectorMessageDocumentTestFixtures
                            .createDocumentWithoutSignature()
                            .toBuilder()
                            .content(businessDocument)
                            .build()
                    )
                    .build()
            )
            .build();
    }

    private ConnectorMessageAttachment attachment(String name) {
        return MessageAttachmentTestFixtures
            .createAttachment()
            .toBuilder()
            .identifier("attachment-" + name)
            .name(name)
            .type(ConnectorAttachmentType.ATTACHMENT)
            .build();
    }

    private void givenAttachments(ConnectorMessageAttachment... attachments) {
        when(attachmentRepository.findByMessageIdentifierAndTypes(any(), any()))
            .thenReturn(List.of(attachments));
    }

    @Test
    void should_refuse_an_attachment_named_like_the_business_document() {
        givenAttachments(attachment("Form_A.pdf"));

        assertThatThrownBy(() -> builder.createAsicContainer(message()))
            .isInstanceOf(ConnectorContainerException.class)
            .hasMessageContaining("[Form_A.pdf]")
            .hasMessageContaining("several files");
    }

    @Test
    void should_compare_the_names_ignoring_the_case() {
        givenAttachments(attachment("FORM_a.PDF"));

        assertThatThrownBy(() -> builder.createAsicContainer(message()))
            .isInstanceOf(ConnectorContainerException.class)
            .hasMessageContaining("several files");
    }

    @Test
    void should_refuse_an_attachment_named_like_the_trust_token() {
        givenAttachments(attachment(ConnectorContainerFileDefinitions.TOKEN_PDF_REF));

        assertThatThrownBy(() -> builder.createAsicContainer(message()))
            .isInstanceOf(ConnectorContainerException.class)
            .hasMessageContaining("several files");
    }

    @Test
    void should_refuse_an_unsafe_attachment_name() {
        givenAttachments(attachment("../evil.txt"));

        assertThatThrownBy(() -> builder.createAsicContainer(message()))
            .isInstanceOf(ConnectorContainerException.class)
            .hasMessageContaining("[../evil.txt]")
            .hasMessageContaining("cannot be used");
    }

    @Test
    void should_refuse_an_attachment_name_which_is_too_long() {
        givenAttachments(attachment("a".repeat(ConnectorContainerFileNames.MAX_LENGTH + 1)));

        assertThatThrownBy(() -> builder.createAsicContainer(message()))
            .isInstanceOf(ConnectorContainerException.class)
            .hasMessageContaining("cannot be used")
            .hasMessageContaining("longer than");
    }

    @Test
    void should_name_the_attachment_whose_stored_content_is_missing() {
        var missing = attachment("missing.txt");
        givenAttachments(missing);
        when(fileStorageProvider.findByIdentifier(eq(missing.identifier()))).thenReturn(null);

        assertThatThrownBy(() -> builder.createAsicContainer(message()))
            .isInstanceOf(ConnectorContainerException.class)
            .hasMessageContaining("No stored content")
            .hasMessageContaining(missing.identifier())
            .hasMessageContaining("missing.txt");
    }

    @Test
    void should_name_the_business_document_whose_stored_content_is_missing() {
        var document = MessageAttachmentTestFixtures.createBusinessDocumentAttachment();
        when(fileStorageProvider.findByIdentifier(eq(document.identifier()))).thenReturn(null);
        givenAttachments();

        assertThatThrownBy(() -> builder.createAsicContainer(message(document)))
            .isInstanceOf(ConnectorContainerException.class)
            .hasMessageContaining("No stored content")
            .hasMessageContaining(document.identifier());
    }

    @Test
    void should_keep_the_content_type_of_the_business_document() {
        givenAttachments();
        var document = MessageAttachmentTestFixtures
            .createBusinessDocumentAttachment()
            .toBuilder()
            .contentType("text/plain")
            .build();

        var container = builder.createAsicContainer(message(document));

        assertThat(container.token().getDocument().getType()).isEqualTo("text/plain");
    }

    @Test
    void should_consider_a_business_document_without_content_type_a_pdf() {
        givenAttachments();
        var document = MessageAttachmentTestFixtures
            .createBusinessDocumentAttachment()
            .toBuilder()
            .contentType(null)
            .build();

        var container = builder.createAsicContainer(message(document));

        assertThat(container.token().getDocument().getType()).isEqualTo("application/pdf");
    }
}
