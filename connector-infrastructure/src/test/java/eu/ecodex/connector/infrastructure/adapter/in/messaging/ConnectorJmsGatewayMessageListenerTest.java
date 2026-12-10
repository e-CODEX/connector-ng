/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatNoException;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.port.api.message.inbound.ConnectorInboundBusinessMessageCommand;
import eu.ecodex.connector.application.port.api.message.inbound.ConnectorInboundBusinessMessageReceiver;
import eu.ecodex.connector.application.port.api.message.inbound.ConnectorInboundEvidenceMessageCommand;
import eu.ecodex.connector.application.port.api.message.inbound.ConnectorInboundEvidenceMessageReceiver;
import eu.ecodex.connector.application.port.spi.ConnectorFileStorageProvider;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageAttachmentRepository;
import eu.ecodex.connector.domain.ConnectorDefaults;
import eu.ecodex.connector.domain.model.businessdomain.ConnectorBusinessDomain;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorAttachmentType;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorMessageAttachment;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorEvidenceType;
import eu.ecodex.connector.infrastructure.adapter.in.messaging.inbound.ConnectorJmsGatewayMessageListener;
import jakarta.jms.JMSException;
import jakarta.jms.MapMessage;
import java.util.ArrayList;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;

@SuppressWarnings("DataFlowIssue")
@DisplayName("ConnectorJmsGatewayMessageListener")
public class ConnectorJmsGatewayMessageListenerTest extends BaseJmsMessageTest {
    @Mock
    private ConnectorMessageAttachmentRepository attachmentRepository;
    @Mock
    private ConnectorFileStorageProvider fileStorageProvider;
    @Mock
    private ConnectorInboundBusinessMessageReceiver inboundMessageReceiver;
    @Mock
    private ConnectorInboundEvidenceMessageReceiver inboundEvidenceReceiver;
    @Mock
    private MapMessage message;

    @InjectMocks
    private ConnectorJmsGatewayMessageListener listener;

    private void stubValidHeader(MapMessage msg, int payloadCount) throws JMSException {
        when(msg.getStringProperty("messageType"))
            .thenReturn("incomingMessage");
        when(msg.getStringProperty("messageId"))
            .thenReturn(
                "9a855348-4ed7-11f1-815b-c6ceea70fe39@domibus.eu"
            );
        when(msg.getIntProperty("totalNumberOfPayloads"))
            .thenReturn(payloadCount);
    }

    private void stubAS4Properties(MapMessage msg) throws JMSException {
        when(msg.getStringProperty("service"))
            .thenReturn("EPO");
        when(msg.getStringProperty("serviceType"))
            .thenReturn("urn:e-codex:services:");
        when(msg.getStringProperty("action"))
            .thenReturn("Form_A");
        when(msg.getStringProperty("fromPartyId"))
            .thenReturn("BL");
        when(msg.getStringProperty("fromPartyType"))
            .thenReturn(
                "urn:oasis:names:tc:ebcore:partyid-type:ecodex"
            );
        when(msg.getStringProperty("fromRole"))
            .thenReturn("GW");
        when(msg.getStringProperty("toPartyId"))
            .thenReturn("RE");
        when(msg.getStringProperty("toPartyType"))
            .thenReturn(
                "urn:oasis:names:tc:ebcore:partyid-type:ecodex"
            );
        when(msg.getStringProperty("toRole"))
            .thenReturn("GW");
        when(msg.getStringProperty("conversationId"))
            .thenReturn("669b78ca-652c-40b8-883e-512be910550b");
        when(msg.getStringProperty("messageId"))
            .thenReturn(
                "9a855348-4ed7-11f1-815b-c6ceea70fe39@domibus.eu"
            );
        when(msg.getStringProperty("refToMessageId"))
            .thenReturn(null);
        when(msg.getStringProperty("originalSender"))
            .thenReturn("alice");
        when(msg.getStringProperty("finalRecipient"))
            .thenReturn("bob");
    }

    private void stubAttachmentPersistence() {
        when(attachmentRepository.save(any()))
            .thenAnswer(invocation -> invocation.getArgument(0));
        when(fileStorageProvider.save(any(), any(byte[].class)))
            .thenReturn(anyString());
    }

    @Nested
    @DisplayName("message validation")
    class MessageValidation {
        @Test
        void should_reject_null_jms_message() {
            assertThatThrownBy(() -> listener.handle(null))
                .isInstanceOf(NullPointerException.class);

            verifyNoInteractions(
                attachmentRepository,
                fileStorageProvider,
                inboundMessageReceiver,
                inboundEvidenceReceiver
            );
        }

        @Test
        void should_reject_message_with_invalid_message_type() throws JMSException {
            when(message.getStringProperty("messageType"))
                .thenReturn("outgoingMessage");

            assertThatThrownBy(() -> listener.handle(message))
                .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(
                attachmentRepository,
                fileStorageProvider,
                inboundMessageReceiver,
                inboundEvidenceReceiver
            );
        }

        @Test
        void should_reject_message_with_missing_message_id() throws JMSException {
            when(message.getStringProperty("messageType"))
                .thenReturn("incomingMessage");
            when(message.getStringProperty("messageId"))
                .thenReturn("");

            assertThatThrownBy(() -> listener.handle(message))
                .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(
                attachmentRepository,
                fileStorageProvider,
                inboundMessageReceiver,
                inboundEvidenceReceiver
            );
        }

        @Test
        void should_reject_message_with_no_payloads() throws JMSException {
            when(message.getStringProperty("messageType"))
                .thenReturn("incomingMessage");
            when(message.getStringProperty("messageId"))
                .thenReturn(
                    "9a855348-4ed7-11f1-815b-c6ceea70fe39@domibus.eu"
                );
            when(message.getIntProperty("totalNumberOfPayloads"))
                .thenReturn(0);

            assertThatThrownBy(() -> listener.handle(message))
                .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(
                attachmentRepository,
                fileStorageProvider,
                inboundMessageReceiver,
                inboundEvidenceReceiver
            );
        }

        @Test
        void should_reject_message_with_missing_payload_description() throws JMSException {
            stubValidHeader(message, 1);
            stubAS4Properties(message);

            when(message.getStringProperty("payload_1_description"))
                .thenReturn("");

            assertThatThrownBy(() -> listener.handle(message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Missing description for payload at index 1");

            verifyNoInteractions(
                attachmentRepository,
                fileStorageProvider,
                inboundMessageReceiver,
                inboundEvidenceReceiver
            );
        }

        @Test
        void should_reject_message_without_transported_evidence() throws JMSException {
            stubValidHeader(message, 1);
            stubAS4Properties(message);

            when(message.getStringProperty("payload_1_description"))
                .thenReturn("ASIC-S");
            when(message.getBytes("payload_1"))
                .thenReturn(new byte[]{1, 2, 3});

            stubAttachmentPersistence();

            assertThatThrownBy(() -> listener.handle(message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Incoming message requires at least one transported evidence");

            verifyNoInteractions(
                inboundMessageReceiver,
                inboundEvidenceReceiver
            );
        }

        @ParameterizedTest
        @CsvSource({
            ",,",
            "BL,,",
            "BL,urn:oasis:names:tc:ebcore:partyid-type:ecodex,"
        })
        void should_reject_message_with_invalid_from_party(
            String id,
            String type,
            String role
        ) throws JMSException {
            stubValidHeader(message, 1);

            when(message.getStringProperty("service"))
                .thenReturn("EPO");
            when(message.getStringProperty("serviceType"))
                .thenReturn("urn:e-codex:services:");
            when(message.getStringProperty("action"))
                .thenReturn("Form_A");
            when(message.getStringProperty("fromPartyId"))
                .thenReturn(id);
            when(message.getStringProperty("fromPartyType"))
                .thenReturn(type);
            when(message.getStringProperty("fromRole"))
                .thenReturn(role);

            assertThatThrownBy(() -> listener.handle(message))
                .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(
                attachmentRepository,
                fileStorageProvider,
                inboundMessageReceiver,
                inboundEvidenceReceiver
            );
        }

        @ParameterizedTest
        @CsvSource({
            ",,",
            "RE,,",
            "RE,urn:oasis:names:tc:ebcore:partyid-type:ecodex,"
        })
        void should_reject_message_with_invalid_to_party(
            String id,
            String type,
            String role
        ) throws JMSException {
            stubValidHeader(message, 1);

            when(message.getStringProperty("service"))
                .thenReturn("EPO");
            when(message.getStringProperty("serviceType"))
                .thenReturn("urn:e-codex:services:");
            when(message.getStringProperty("action"))
                .thenReturn("Form_A");

            when(message.getStringProperty("fromPartyId"))
                .thenReturn("BL");
            when(message.getStringProperty("fromPartyType"))
                .thenReturn(
                    "urn:oasis:names:tc:ebcore:partyid-type:ecodex"
                );
            when(message.getStringProperty("fromRole"))
                .thenReturn("GW");

            when(message.getStringProperty("toPartyId"))
                .thenReturn(id);
            when(message.getStringProperty("toPartyType"))
                .thenReturn(type);
            when(message.getStringProperty("toRole"))
                .thenReturn(role);

            assertThatThrownBy(() -> listener.handle(message))
                .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(
                attachmentRepository,
                fileStorageProvider,
                inboundMessageReceiver,
                inboundEvidenceReceiver
            );
        }
    }

    @Nested
    @DisplayName("failure after the files were copied")
    class FailureAfterTheFilesWereCopied {
        private void stubBusinessMessage() throws JMSException {
            stubValidHeader(message, 3);
            stubAS4Properties(message);
            when(message.getStringProperty("payload_1_description")).thenReturn("messageContent");
            when(message.getStringProperty("payload_1_name")).thenReturn("Form_A.xml");
            when(message.getBytes("payload_1")).thenReturn("<xml/>".getBytes());
            when(message.getStringProperty("payload_2_description")).thenReturn("ASIC-S");
            when(message.getStringProperty("payload_2_name")).thenReturn("container.asics");
            when(message.getBytes("payload_2")).thenReturn(new byte[]{1, 2, 3});
            // not read when a copy fails before it
            lenient().when(message.getStringProperty("payload_3_description")).thenReturn(
                ConnectorEvidenceType.SUBMISSION_ACCEPTANCE.name());
            lenient().when(message.getStringProperty("payload_3_name")).thenReturn("acceptance.xml");
            lenient().when(message.getBytes("payload_3")).thenReturn("<evidence/>".getBytes());
        }

        @Test
        void should_remove_the_copied_files_when_the_receiver_fails() throws JMSException {
            stubBusinessMessage();
            var identifiers = new ArrayList<String>();
            when(attachmentRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
            when(fileStorageProvider.save(any(), any(byte[].class))).thenAnswer(invocation -> {
                ConnectorMessageAttachment attachment = invocation.getArgument(0);
                identifiers.add(attachment.identifier());
                return attachment.identifier();
            });
            doThrow(new IllegalStateException("receiver failed"))
                .when(inboundMessageReceiver).execute(any());

            assertThatThrownBy(() -> listener.handle(message))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("receiver failed");

            assertThat(identifiers).hasSize(2);
            identifiers.forEach(
                identifier -> verify(fileStorageProvider).deleteByIdentifier(identifier)
            );
        }

        @Test
        void should_remove_the_copied_files_and_the_failed_one_when_a_later_copy_fails()
            throws JMSException {
            stubBusinessMessage();
            var identifiers = new ArrayList<String>();
            when(attachmentRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
            when(fileStorageProvider.save(any(), any(byte[].class))).thenAnswer(invocation -> {
                ConnectorMessageAttachment attachment = invocation.getArgument(0);
                identifiers.add(attachment.identifier());
                if (identifiers.size() == 2) {
                    throw new IllegalStateException("storage down");
                }
                return attachment.identifier();
            });

            assertThatThrownBy(() -> listener.handle(message))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("storage down");

            assertThat(identifiers).hasSize(2);
            identifiers.forEach(
                identifier -> verify(fileStorageProvider).deleteByIdentifier(identifier)
            );
            verifyNoInteractions(inboundMessageReceiver);
        }

        @Test
        void should_throw_the_failure_of_the_processing_when_a_file_cannot_be_removed()
            throws JMSException {
            stubBusinessMessage();
            when(attachmentRepository.save(any()))
                .thenAnswer(invocation -> invocation.getArgument(0));
            when(fileStorageProvider.save(any(), any(byte[].class))).thenReturn("saved");
            doThrow(new IllegalStateException("cannot delete"))
                .when(fileStorageProvider).deleteByIdentifier(anyString());
            doThrow(new IllegalStateException("receiver failed"))
                .when(inboundMessageReceiver).execute(any());

            assertThatThrownBy(() -> listener.handle(message))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("receiver failed");

            verify(fileStorageProvider, times(2)).deleteByIdentifier(anyString());
        }

        @Test
        void should_not_remove_any_file_when_the_message_is_processed() throws JMSException {
            stubBusinessMessage();
            stubAttachmentPersistence();

            assertThatNoException().isThrownBy(() -> listener.handle(message));

            verify(fileStorageProvider, never()).deleteByIdentifier(anyString());
        }
    }

    @Nested
    @DisplayName("business message processing")
    class BusinessMessageProcessing {
        @Test
        void should_publish_business_message_successfully() throws JMSException {
            stubValidHeader(message, 4);
            stubAS4Properties(message);
            // payload 1: the required messageContent
            when(message.getStringProperty("payload_1_description")).thenReturn("messageContent");
            when(message.getStringProperty("payload_1_name")).thenReturn("Form_A.xml");
            when(message.getBytes("payload_1")).thenReturn("<xml/>".getBytes());
            // payload 2: ASIC-S
            when(message.getStringProperty("payload_2_description")).thenReturn("ASIC-S");
            when(message.getStringProperty("payload_2_name")).thenReturn("container.asics");
            when(message.getBytes("payload_2")).thenReturn(new byte[]{1, 2, 3});
            // payload 3: xml trust token
            when(message.getStringProperty("payload_3_description")).thenReturn("tokenXML");
            when(message.getStringProperty("payload_3_name")).thenReturn("tokenXML.xml");
            when(message.getBytes("payload_3")).thenReturn("<xml/>".getBytes());
            // payload 4: evidence
            when(message.getStringProperty("payload_4_description")).thenReturn(
                ConnectorEvidenceType.SUBMISSION_ACCEPTANCE.name());
            when(message.getStringProperty("payload_4_name")).thenReturn("submission_acceptance"
                                                                             + ".xml");
            when(message.getBytes("payload_4")).thenReturn("<evidence/>".getBytes());

            stubAttachmentPersistence();

            assertThatNoException().isThrownBy(() -> listener.handle(message));

            var captor = ArgumentCaptor.forClass(ConnectorInboundBusinessMessageCommand.class);
            verify(inboundMessageReceiver).execute(captor.capture());

            var command = captor.getValue();
            assertThat(command).isNotNull();
            assertThat(command.businessDomainIdentifier())
                .isEqualTo(ConnectorBusinessDomain.DEFAULT_BUSINESS_DOMAIN_ID);
            assertThat(command.gatewayName())
                .isEqualTo(ConnectorDefaults.DEFAULT_GATEWAY_NAME);
            assertThat(command.as4Properties()).isNotNull();
            assertThat(command.as4Properties().ebmsMessageIdentifier())
                .isEqualTo("9a855348-4ed7-11f1-815b-c6ceea70fe39@domibus.eu");
            assertThat(command.businessContent()).isNotNull();
            assertThat(command.businessContent().xmlContent().name()).isEqualTo("Form_A.xml");
            assertThat(command.businessContent().xmlContent().type())
                .isEqualTo(ConnectorAttachmentType.BUSINESS_CONTENT);
            assertThat(command.attachments()).hasSize(2);
            assertThat(command.transportedEvidences()).hasSize(1);
            assertThat(command.transportedEvidences().getFirst().type())
                .isEqualTo(ConnectorEvidenceType.SUBMISSION_ACCEPTANCE);

            verify(inboundEvidenceReceiver, never()).execute(any());
            verify(attachmentRepository, times(3)).save(any());
            verify(fileStorageProvider, times(3)).save(any(), any(byte[].class));
        }

        @Test
        void should_use_fallback_name_when_payload_name_is_blank() throws JMSException {
            stubValidHeader(message, 2);
            stubAS4Properties(message);

            when(message.getStringProperty("payload_1_description")).thenReturn("messageContent");
            when(message.getStringProperty("payload_1_name")).thenReturn(null);
            when(message.getBytes("payload_1")).thenReturn("<xml/>".getBytes());

            when(message.getStringProperty("payload_2_description")).thenReturn(
                ConnectorEvidenceType.SUBMISSION_ACCEPTANCE.name());
            when(message.getStringProperty("payload_2_name")).thenReturn(null);
            when(message.getBytes("payload_2")).thenReturn("<evidence/>".getBytes());

            stubAttachmentPersistence();

            assertThatNoException().isThrownBy(() -> listener.handle(message));

            var captor = ArgumentCaptor.forClass(ConnectorInboundBusinessMessageCommand.class);
            verify(inboundMessageReceiver).execute(captor.capture());

            var command = captor.getValue();
            assertThat(command.businessContent().xmlContent().name()).isEqualTo("messagecontent");

            verify(inboundEvidenceReceiver, never()).execute(any());
        }

        @Test
        void should_set_the_content_type_of_each_payload() throws JMSException {
            stubValidHeader(message, 4);
            stubAS4Properties(message);

            when(message.getStringProperty("payload_1_description")).thenReturn("messageContent");
            when(message.getStringProperty("payload_1_name")).thenReturn("Form_A.xml");
            when(message.getBytes("payload_1")).thenReturn("<xml/>".getBytes());

            when(message.getStringProperty("payload_2_description")).thenReturn("ASIC-S");
            when(message.getStringProperty("payload_2_name")).thenReturn("container.asics");
            when(message.getBytes("payload_2")).thenReturn(new byte[]{1, 2, 3});

            when(message.getStringProperty("payload_3_description")).thenReturn("tokenXML");
            when(message.getStringProperty("payload_3_name")).thenReturn("tokenXML.xml");
            when(message.getBytes("payload_3")).thenReturn("<xml/>".getBytes());

            when(message.getStringProperty("payload_4_description")).thenReturn(
                ConnectorEvidenceType.SUBMISSION_ACCEPTANCE.name());
            when(message.getStringProperty("payload_4_name")).thenReturn("evidence.xml");
            when(message.getBytes("payload_4")).thenReturn("<evidence/>".getBytes());

            stubAttachmentPersistence();

            listener.handle(message);

            var captor = ArgumentCaptor.forClass(ConnectorInboundBusinessMessageCommand.class);
            verify(inboundMessageReceiver).execute(captor.capture());
            var command = captor.getValue();

            // the business content is text/xml
            assertThat(command.businessContent().xmlContent().contentType())
                .isEqualTo("text/xml");

            var asics = command.attachments().stream()
                               .filter(a -> a.type() == ConnectorAttachmentType.ASICS)
                               .findFirst().orElseThrow();
            assertThat(asics.contentType()).isEqualTo("application/vnd.etsi.asic-s+zip");
            assertThat(asics.size()).isEqualTo(3);

            // the XML token stays text/xml, as the 6.x connector and the backends expect
            var token = command.attachments().stream()
                               .filter(a -> a.type() == ConnectorAttachmentType.XML_TOKEN)
                               .findFirst().orElseThrow();
            assertThat(token.contentType()).isEqualTo("text/xml");
            assertThat(token.name()).isEqualTo("tokenXML.xml");
        }

        @Test
        void should_match_the_payload_description_whatever_its_case() throws JMSException {
            stubValidHeader(message, 3);
            stubAS4Properties(message);

            when(message.getStringProperty("payload_1_description")).thenReturn("MESSAGECONTENT");
            when(message.getStringProperty("payload_1_name")).thenReturn("Form_A.xml");
            when(message.getBytes("payload_1")).thenReturn("<xml/>".getBytes());

            when(message.getStringProperty("payload_2_description")).thenReturn("TOKENXML");
            when(message.getStringProperty("payload_2_name")).thenReturn(null);
            when(message.getBytes("payload_2")).thenReturn("<xml/>".getBytes());

            when(message.getStringProperty("payload_3_description")).thenReturn(
                ConnectorEvidenceType.SUBMISSION_ACCEPTANCE.name());
            when(message.getStringProperty("payload_3_name")).thenReturn(null);
            when(message.getBytes("payload_3")).thenReturn("<evidence/>".getBytes());

            stubAttachmentPersistence();

            listener.handle(message);

            var captor = ArgumentCaptor.forClass(ConnectorInboundBusinessMessageCommand.class);
            verify(inboundMessageReceiver).execute(captor.capture());
            var command = captor.getValue();

            assertThat(command.businessContent().xmlContent().contentType())
                .isEqualTo("text/xml");
            assertThat(command.attachments()).hasSize(1);
            assertThat(command.attachments().getFirst().type())
                .isEqualTo(ConnectorAttachmentType.XML_TOKEN);
            assertThat(command.attachments().getFirst().contentType()).isEqualTo("text/xml");
            // fallback name: the description in lower case
            assertThat(command.attachments().getFirst().name()).isEqualTo("tokenxml");
        }

        @Test
        void should_continue_processing_when_message_contains_unknown_payload()
            throws JMSException {
            stubValidHeader(message, 5);
            stubAS4Properties(message);

            // Business content
            when(message.getStringProperty("payload_1_description"))
                .thenReturn("messageContent");
            when(message.getStringProperty("payload_1_name"))
                .thenReturn("Form_A.xml");
            when(message.getBytes("payload_1"))
                .thenReturn("<xml/>".getBytes());

            // ASIC-S
            when(message.getStringProperty("payload_2_description"))
                .thenReturn("ASIC-S");
            when(message.getStringProperty("payload_2_name"))
                .thenReturn("container.asics");
            when(message.getBytes("payload_2"))
                .thenReturn(new byte[]{1, 2, 3});

            // XML trust token
            when(message.getStringProperty("payload_3_description"))
                .thenReturn("tokenXML");
            when(message.getStringProperty("payload_3_name"))
                .thenReturn("tokenXML.xml");
            when(message.getBytes("payload_3"))
                .thenReturn("<xml/>".getBytes());

            // Evidence
            when(message.getStringProperty("payload_4_description"))
                .thenReturn(
                    ConnectorEvidenceType.SUBMISSION_ACCEPTANCE.name()
                );
            when(message.getStringProperty("payload_4_name"))
                .thenReturn("submission_acceptance.xml");
            when(message.getBytes("payload_4"))
                .thenReturn("<evidence/>".getBytes());

            // Unknown payload
            when(message.getStringProperty("payload_5_description"))
                .thenReturn("weirdPayload");
            when(message.getStringProperty("payload_5_name"))
                .thenReturn("weird.xml");
            when(message.getBytes("payload_5"))
                .thenReturn(new byte[]{9});

            stubAttachmentPersistence();

            assertThatNoException()
                .isThrownBy(() -> listener.handle(message));

            verify(inboundMessageReceiver).execute(any());
            verify(inboundEvidenceReceiver, never()).execute(any());
            verify(attachmentRepository, times(3)).save(any());
            verify(fileStorageProvider, times(3)).save(any(), any(byte[].class));
        }
    }

    @Nested
    @DisplayName("evidence message processing")
    class EvidenceMessageProcessing {
        @Test
        void should_publish_evidence_only_message_to_evidence_processor() throws JMSException {
            stubValidHeader(message, 1);
            stubAS4Properties(message);

            when(message.getStringProperty("payload_1_description"))
                .thenReturn(
                    ConnectorEvidenceType.SUBMISSION_ACCEPTANCE.name()
                );
            when(message.getBytes("payload_1"))
                .thenReturn("<evidence/>".getBytes());

            assertThatNoException()
                .isThrownBy(() -> listener.handle(message));

            var captor = ArgumentCaptor.forClass(ConnectorInboundEvidenceMessageCommand.class);
            verify(inboundEvidenceReceiver).execute(captor.capture());

            var command = captor.getValue();
            assertThat(command).isNotNull();
            assertThat(command.businessDomainIdentifier())
                .isEqualTo(ConnectorBusinessDomain.DEFAULT_BUSINESS_DOMAIN_ID);
            assertThat(command.gatewayName())
                .isEqualTo(ConnectorDefaults.DEFAULT_GATEWAY_NAME);
            assertThat(command.as4Properties()).isNotNull();
            assertThat(command.as4Properties().ebmsMessageIdentifier())
                .isEqualTo("9a855348-4ed7-11f1-815b-c6ceea70fe39@domibus.eu");
            assertThat(command.transportedEvidences()).hasSize(1);
            assertThat(command.transportedEvidences().getFirst().type())
                .isEqualTo(ConnectorEvidenceType.SUBMISSION_ACCEPTANCE);

            verify(inboundMessageReceiver, never()).execute(any());
            verifyNoInteractions(attachmentRepository, fileStorageProvider);
        }
    }
}
