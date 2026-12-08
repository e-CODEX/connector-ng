/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.message.outbound;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.exception.message.ConnectorMessageException;
import eu.ecodex.connector.application.port.api.message.ConnectorMessageAttachmentLinker;
import eu.ecodex.connector.application.port.spi.ConnectorMessageEventPublisher;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageRepository;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorAttachmentType;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorMessageAttachment;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import eu.ecodex.connector.message.MessageAttachmentTestFixtures;
import eu.ecodex.connector.message.MessageContentTestFixtures;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorOutboundBusinessMessageStagerService")
public class ConnectorOutboundBusinessMessageStagerServiceTest {
    @Mock
    private ConnectorMessageEventPublisher<ConnectorBusinessMessage> outboundMessagePipelinePublisher;
    @Mock
    private ConnectorMessageRepository messageRepository;
    @Mock
    private ConnectorMessageAttachmentLinker attachmentLinkerService;

    @InjectMocks
    private ConnectorOutboundBusinessMessageStagerService outboundMessageStagerService;

    private ConnectorBusinessMessage createMessage() {
        var message = BusinessMessageTestFixtures.createOutboundMessage();

        return message
            .toBuilder()
            .businessContent(MessageContentTestFixtures.createContent())
            .attachments(List.of(MessageAttachmentTestFixtures.createAttachment()))
            .build();
    }

    private ConnectorBusinessMessage withDetachedSignature(
        ConnectorBusinessMessage message, ConnectorMessageAttachment signature) {
        var content = message.businessContent();

        assert content.businessDocument() != null;
        return message
            .toBuilder()
            .businessContent(
                content
                    .toBuilder()
                    .businessDocument(
                        content.businessDocument()
                               .toBuilder()
                               .detachedSignature(signature)
                               .build()
                    )
                    .build()
            )
            .build();
    }

    @Nested
    @DisplayName("when staging succeeds")
    class WhenStagingSucceeds {
        @Test
        void should_stage_the_message_with_its_attachments() {
            var message = withDetachedSignature(createMessage(), null);
            when(messageRepository.save(message)).thenReturn(message);
            doNothing().when(attachmentLinkerService).execute(any(), any(), any());

            outboundMessageStagerService.execute(message);

            verify(messageRepository).save(message);
            assert message.attachments() != null;
            verify(attachmentLinkerService).execute(
                message.attachments().getFirst().identifier(),
                message.identifier(),
                ConnectorAttachmentType.ATTACHMENT
            );
            verify(attachmentLinkerService).execute(
                message.businessContent().xmlContent().identifier(),
                message.identifier(),
                ConnectorAttachmentType.BUSINESS_CONTENT
            );
            assert message.businessContent().businessDocument() != null;
            verify(attachmentLinkerService).execute(
                message.businessContent().businessDocument().content().identifier(),
                message.identifier(),
                ConnectorAttachmentType.BUSINESS_DOCUMENT
            );
            verify(outboundMessagePipelinePublisher).publish(message);
        }

        @Test
        void should_stage_the_message_without_attachments() {
            var message = withDetachedSignature(createMessage(), null)
                .toBuilder()
                .attachments(null)
                .build();
            when(messageRepository.save(message)).thenReturn(message);
            doNothing().when(attachmentLinkerService).execute(any(), any(), any());

            outboundMessageStagerService.execute(message);

            verify(messageRepository).save(message);
            verify(attachmentLinkerService).execute(
                message.businessContent().xmlContent().identifier(),
                message.identifier(),
                ConnectorAttachmentType.BUSINESS_CONTENT
            );
            assert message.businessContent().businessDocument() != null;
            verify(attachmentLinkerService).execute(
                message.businessContent().businessDocument().content().identifier(),
                message.identifier(),
                ConnectorAttachmentType.BUSINESS_DOCUMENT
            );
            verify(attachmentLinkerService, never()).execute(
                any(),
                any(),
                eq(ConnectorAttachmentType.ATTACHMENT)
            );
            verify(outboundMessagePipelinePublisher).publish(message);
        }

        @Test
        void should_link_the_detached_signature_when_present() {
            var signature = MessageAttachmentTestFixtures.createAttachment();
            var message = withDetachedSignature(createMessage(), signature);
            when(messageRepository.save(message)).thenReturn(message);
            doNothing().when(attachmentLinkerService).execute(any(), any(), any());

            outboundMessageStagerService.execute(message);

            verify(attachmentLinkerService).execute(
                signature.identifier(),
                message.identifier(),
                ConnectorAttachmentType.DETACHED_SIGNATURE
            );
            verify(outboundMessagePipelinePublisher).publish(message);
        }

        @Test
        void should_stage_a_message_without_business_document() {
            var message = createMessage()
                .toBuilder()
                .businessContent(
                    MessageContentTestFixtures.createContent()
                                              .toBuilder()
                                              .businessDocument(null)
                                              .build()
                )
                .attachments(null)
                .build();
            when(messageRepository.save(message)).thenReturn(message);

            outboundMessageStagerService.execute(message);

            verify(attachmentLinkerService).execute(
                message.businessContent().xmlContent().identifier(),
                message.identifier(),
                ConnectorAttachmentType.BUSINESS_CONTENT
            );
            verify(attachmentLinkerService, never()).execute(
                any(), any(), eq(ConnectorAttachmentType.BUSINESS_DOCUMENT));
            verify(attachmentLinkerService, never()).execute(
                any(), any(), eq(ConnectorAttachmentType.DETACHED_SIGNATURE));
            verify(outboundMessagePipelinePublisher).publish(message);
        }

        @Test
        void should_not_link_a_detached_signature_when_absent() {
            var message = withDetachedSignature(createMessage(), null);
            when(messageRepository.save(message)).thenReturn(message);
            doNothing().when(attachmentLinkerService).execute(any(), any(), any());

            outboundMessageStagerService.execute(message);

            verify(attachmentLinkerService, never()).execute(
                any(),
                any(),
                eq(ConnectorAttachmentType.DETACHED_SIGNATURE)
            );
            verify(outboundMessagePipelinePublisher).publish(message);
        }
    }

    @SuppressWarnings("DataFlowIssue")
    @Nested
    @DisplayName("when the message cannot be staged")
    class WhenTheMessageCannotBeStaged {
        @Test
        void should_fail_if_the_message_is_null() {
            assertThatThrownBy(() -> outboundMessageStagerService.execute(null))
                .isInstanceOf(NullPointerException.class);

            verifyNoInteractions(
                outboundMessagePipelinePublisher,
                messageRepository,
                attachmentLinkerService
            );
        }

        @Test
        void should_fail_when_an_attachment_is_unknown() {
            var message = createMessage();
            when(messageRepository.save(message)).thenReturn(message);
            doThrow(IllegalStateException.class)
                .when(attachmentLinkerService).execute(any(), any(), any());

            assertThatThrownBy(() -> outboundMessageStagerService.execute(message))
                .isInstanceOf(IllegalStateException.class);

            verify(messageRepository).save(message);
            verify(attachmentLinkerService).execute(any(), any(), any());
            verifyNoInteractions(outboundMessagePipelinePublisher);
        }

        @Test
        void should_fail_when_linking_the_detached_signature_fails() {
            var signature = MessageAttachmentTestFixtures.createAttachment();
            var message = withDetachedSignature(createMessage(), signature)
                .toBuilder()
                .attachments(null)
                .build();
            when(messageRepository.save(message)).thenReturn(message);
            doNothing().when(attachmentLinkerService).execute(
                any(), any(), eq(ConnectorAttachmentType.BUSINESS_CONTENT));
            doNothing().when(attachmentLinkerService).execute(
                any(), any(), eq(ConnectorAttachmentType.BUSINESS_DOCUMENT));
            doThrow(IllegalStateException.class).when(attachmentLinkerService).execute(
                any(), any(), eq(ConnectorAttachmentType.DETACHED_SIGNATURE));

            assertThatThrownBy(() -> outboundMessageStagerService.execute(message))
                .isInstanceOf(IllegalStateException.class);

            verifyNoInteractions(outboundMessagePipelinePublisher);
        }
    }
}

