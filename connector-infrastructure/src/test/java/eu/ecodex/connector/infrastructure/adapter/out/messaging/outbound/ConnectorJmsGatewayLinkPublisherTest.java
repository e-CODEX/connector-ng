/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.messaging.outbound;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.port.api.transport.ConnectorRegisterMessageTransportStep;
import eu.ecodex.connector.application.port.spi.ConnectorFileStorageProvider;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageAttachmentRepository;
import eu.ecodex.connector.domain.ConnectorDefaults;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.domain.model.message.ConnectorMessageAS4Properties;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorAttachmentType;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorMessageAttachment;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus;
import eu.ecodex.connector.infrastructure.adapter.out.messaging.AbstractJmsPublisherTest;
import eu.ecodex.connector.message.AS4PropertiesTestFixtures;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import eu.ecodex.connector.message.EvidenceMessageTestFixtures;
import eu.ecodex.connector.message.MessageAttachmentTestFixtures;
import eu.ecodex.connector.pmode.ActionTestFixtures;
import eu.ecodex.connector.pmode.PartyTestFixtures;
import jakarta.jms.MapMessage;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Tests the publisher against a real, in-memory ActiveMQ broker: what it sends to the gateway
 * submission queue is read back from that queue.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorJmsGatewayLinkPublisher")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod", "DataFlowIssue"})
class ConnectorJmsGatewayLinkPublisherTest extends AbstractJmsPublisherTest {
    private static final byte[] CONTENT = "<content/>".getBytes(StandardCharsets.UTF_8);
    private static final byte[] ASICS = {1, 2, 3, 4};
    private static final byte[] TOKEN = "<token/>".getBytes(StandardCharsets.UTF_8);
    private final ConnectorMessageAttachment asics = MessageAttachmentTestFixtures
        .createAttachment().toBuilder()
        .identifier("asics-identifier")
        .type(ConnectorAttachmentType.ASICS)
        .contentType("application/vnd.etsi.asic-s+zip")
        .name("ASIC-S.zip")
        .build();
    private final ConnectorMessageAttachment xmlToken =
        MessageAttachmentTestFixtures.createXMLTrustOKTokenAttachment();
    @Mock
    private ConnectorMessageAttachmentRepository attachmentRepository;
    @Mock
    private ConnectorFileStorageProvider fileStorageProvider;
    @Mock
    private ConnectorRegisterMessageTransportStep registerTransportStep;
    private ConnectorJmsGatewayLinkPublisher publisher;

    @BeforeEach
    void createThePublisher() {
        publisher = new ConnectorJmsGatewayLinkPublisher(
            broker.jmsTemplate(), attachmentRepository, fileStorageProvider,
            registerTransportStep, queueProperties
        );
    }

    private void givenTheStoredFiles(ConnectorBusinessMessage message) {
        when(fileStorageProvider.findByIdentifier(
            message.businessContent().xmlContent().identifier())).thenReturn(CONTENT);
        when(fileStorageProvider.findByIdentifier(asics.identifier())).thenReturn(ASICS);
        when(fileStorageProvider.findByIdentifier(xmlToken.identifier())).thenReturn(TOKEN);
        when(attachmentRepository.findByMessageIdentifierAndTypes(
            message.identifier(),
            List.of(ConnectorAttachmentType.ASICS, ConnectorAttachmentType.XML_TOKEN)
        )).thenReturn(List.of(asics, xmlToken));
    }

    private MapMessage submitted() {
        var received = broker.receive(GATEWAY_SUBMISSION);
        assertThat(received).isInstanceOf(MapMessage.class);
        return (MapMessage) received;
    }

    @Test
    void should_refuse_a_missing_message() {
        assertThatNullPointerException().isThrownBy(() -> publisher.publish(null));
    }

    @Nested
    @DisplayName("publishing a business message")
    class PublishingABusinessMessage {
        private final ConnectorBusinessMessage message =
            BusinessMessageTestFixtures.createOutboundMessage();

        @BeforeEach
        void publish() {
            givenTheStoredFiles(message);
            publisher.publish(message);
        }

        @Test
        void should_register_the_submission_of_the_message() {
            verify(registerTransportStep).execute(
                message,
                ConnectorMessageTransportStatus.SUBMITTED
            );
            verify(registerTransportStep, times(1)).execute(any(), any());
        }

        @Test
        void should_send_a_submit_message_to_the_gateway_submission_queue() throws Exception {
            var sent = submitted();

            assertThat(sent.getStringProperty("messageType")).isEqualTo("submitMessage");
            assertThat(sent.getBooleanProperty("putAttachmentInQueue")).isFalse();
        }

        @Test
        void should_identify_the_message_by_its_connector_identifier_without_ebms_identifier()
            throws Exception {
            assertThat(submitted().getStringProperty("messageId"))
                .isEqualTo(message.identifier());
        }

        @Test
        void should_write_the_sender_and_the_recipient() throws Exception {
            var sent = submitted();

            assertThat(sent.getStringProperty("originalSender"))
                .isEqualTo(AS4PropertiesTestFixtures.ORIGINAL_SENDER);
            assertThat(sent.getStringProperty("finalRecipient"))
                .isEqualTo(AS4PropertiesTestFixtures.FINAL_RECIPIENT);
        }

        @Test
        void should_write_the_service_and_the_action() throws Exception {
            var sent = submitted();

            assertThat(sent.getStringProperty("service"))
                .isEqualTo(ConnectorDefaults.DEFAULT_TEST_SERVICE_NAME);
            assertThat(sent.getStringProperty("serviceType"))
                .isEqualTo(ConnectorDefaults.DEFAULT_TEST_SERVICE_TYPE);
            assertThat(sent.getStringProperty("action")).isEqualTo(ActionTestFixtures.ACTION_NAME);
        }

        @Test
        void should_write_the_parties_with_their_types_and_roles() throws Exception {
            var sent = submitted();

            assertThat(sent.getStringProperty("fromPartyId")).isEqualTo("BL");
            assertThat(sent.getStringProperty("fromPartyType"))
                .isEqualTo(PartyTestFixtures.PARTY_ID_TYPE);
            assertThat(sent.getStringProperty("fromRole")).isEqualTo("GW");
            assertThat(sent.getStringProperty("toPartyId")).isEqualTo("RE");
            assertThat(sent.getStringProperty("toPartyType"))
                .isEqualTo(PartyTestFixtures.PARTY_ID_TYPE);
            assertThat(sent.getStringProperty("toRole")).isEqualTo("GW");
        }

        @Test
        void should_write_the_conversation_but_not_a_missing_reference() throws Exception {
            var sent = submitted();

            assertThat(sent.getStringProperty("conversationId"))
                .isEqualTo(AS4PropertiesTestFixtures.CONVERSATION_IDENTIFIER);
            assertThat(sent.propertyExists("refToMessageId")).isFalse();
        }

        @Test
        void should_send_the_content_the_asics_and_the_token_in_this_order() throws Exception {
            var sent = submitted();

            assertThat(sent.getStringProperty("totalNumberOfPayloads")).isEqualTo("3");
            assertThat(sent.getBytes("payload_1")).isEqualTo(CONTENT);
            assertThat(sent.getBytes("payload_2")).isEqualTo(ASICS);
            assertThat(sent.getBytes("payload_3")).isEqualTo(TOKEN);
        }

        @Test
        void should_describe_the_content() throws Exception {
            var sent = submitted();

            assertThat(sent.getStringProperty("payload_1_mimeType")).isEqualTo("text/xml");
            assertThat(sent.getStringProperty("payload_1_description")).isEqualTo("messageContent");
            assertThat(sent.getStringProperty("payload_1_name")).isEqualTo("messageContent");
            assertThat(sent.getStringProperty("payload_1_fileName")).isEqualTo("messageContent");
        }

        @Test
        void should_describe_the_asics_and_the_token_with_the_data_of_their_attachment()
            throws Exception {
            var sent = submitted();

            assertThat(sent.getStringProperty("payload_2_mimeType")).isEqualTo(asics.contentType());
            assertThat(sent.getStringProperty("payload_2_description")).isEqualTo("ASIC-S");
            assertThat(sent.getStringProperty("payload_2_name")).isEqualTo("ASIC-S.zip");
            assertThat(sent.getStringProperty("payload_2_fileName")).isEqualTo("ASIC-S.zip");
            assertThat(sent.getStringProperty("payload_3_mimeType"))
                .isEqualTo(xmlToken.contentType());
            assertThat(sent.getStringProperty("payload_3_description")).isEqualTo("tokenXML");
            assertThat(sent.getStringProperty("payload_3_name")).isEqualTo(xmlToken.name());
        }

        @Test
        void should_give_each_payload_its_own_content_identifier() throws Exception {
            var sent = submitted();

            var identifiers = new HashSet<String>();
            for (var index = 1; index <= 3; index++) {
                var identifier = sent.getStringProperty("payload_" + index + "_mimeContentId");
                assertThat(identifier).startsWith("cid:payload_");
                identifiers.add(identifier);
            }
            assertThat(identifiers).hasSize(3);
        }

        @Test
        void should_send_a_single_message() {
            submitted();

            assertThat(broker.staysEmpty(GATEWAY_SUBMISSION)).isTrue();
        }
    }

    @Nested
    @DisplayName("the identification of the message")
    class TheIdentificationOfTheMessage {
        @Test
        void should_identify_the_message_by_its_ebms_identifier_when_it_has_one() throws Exception {
            var as4Properties = AS4PropertiesTestFixtures.defaultAS4Properties()
                                                         .ebmsMessageIdentifier("ebms-1@gateway")
                                                         .build();
            var message = BusinessMessageTestFixtures.createOutboundMessage()
                                                     .toBuilder()
                                                     .as4Properties(as4Properties)
                                                     .build();
            givenTheStoredFiles(message);

            publisher.publish(message);

            assertThat(submitted().getStringProperty("messageId")).isEqualTo("ebms-1@gateway");
        }

        @Test
        void should_write_the_reference_and_omit_a_missing_conversation() throws Exception {
            var message = BusinessMessageTestFixtures
                .createOutboundMessage()
                .toBuilder()
                .as4Properties(AS4PropertiesTestFixtures.defaultAS4Properties()
                                                        .conversationIdentifier(null)
                                                        .referenceToIdentifier("referenced-1")
                                                        .build())
                .build();
            givenTheStoredFiles(message);

            publisher.publish(message);

            var sent = submitted();
            assertThat(sent.getStringProperty("refToMessageId")).isEqualTo("referenced-1");
            assertThat(sent.propertyExists("conversationId")).isFalse();
        }
    }

    @Nested
    @DisplayName("the attachments of the message")
    class TheAttachmentsOfTheMessage {
        @Test
        void should_only_look_for_the_asics_and_the_token() {
            var message = BusinessMessageTestFixtures.createOutboundMessage();
            givenTheStoredFiles(message);

            publisher.publish(message);

            verify(attachmentRepository).findByMessageIdentifierAndTypes(
                message.identifier(),
                List.of(ConnectorAttachmentType.ASICS, ConnectorAttachmentType.XML_TOKEN)
            );
        }

        @Test
        void should_send_only_the_content_when_the_message_has_no_attachment() throws Exception {
            var message = BusinessMessageTestFixtures.createOutboundMessage();
            when(fileStorageProvider.findByIdentifier(
                message.businessContent().xmlContent().identifier())).thenReturn(CONTENT);
            when(attachmentRepository.findByMessageIdentifierAndTypes(any(), any()))
                .thenReturn(List.of());

            publisher.publish(message);

            var sent = submitted();
            assertThat(sent.getStringProperty("totalNumberOfPayloads")).isEqualTo("1");
            assertThat(sent.itemExists("payload_2")).isFalse();
        }

        @Test
        void should_describe_an_attachment_of_another_type_as_unknown() throws Exception {
            var message = BusinessMessageTestFixtures.createOutboundMessage();
            var other = MessageAttachmentTestFixtures.createAttachment();
            when(fileStorageProvider.findByIdentifier(any())).thenReturn(CONTENT);
            when(attachmentRepository.findByMessageIdentifierAndTypes(any(), any()))
                .thenReturn(List.of(other));

            publisher.publish(message);

            assertThat(submitted().getStringProperty("payload_2_description"))
                .isEqualTo("Unknown");
        }
    }

    @Nested
    @DisplayName("the evidences of the message")
    class TheEvidencesOfTheMessage {
        @Test
        void should_send_each_evidence_after_the_attachments() throws Exception {
            var message = BusinessMessageTestFixtures.createMessageWithSubmissionAcceptanceEvidence();
            givenTheStoredFiles(message);

            publisher.publish(message);

            var sent = submitted();
            assertThat(sent.getStringProperty("totalNumberOfPayloads")).isEqualTo("4");
            assertThat(sent.getBytes("payload_4")).isEqualTo(new byte[]{1, 2, 3});
            assertThat(sent.getStringProperty("payload_4_mimeType")).isEqualTo("text/xml");
            assertThat(sent.getStringProperty("payload_4_description"))
                .isEqualTo("SUBMISSION_ACCEPTANCE");
            assertThat(sent.getStringProperty("payload_4_name")).isEqualTo("SUBMISSION_ACCEPTANCE");
        }

        @Test
        void should_send_an_evidence_message_with_only_its_evidences() throws Exception {
            var message = EvidenceMessageTestFixtures.createDeliveryEvidenceMessage();

            publisher.publish(message);

            var sent = submitted();
            assertThat(sent.getStringProperty("messageType")).isEqualTo("submitMessage");
            assertThat(sent.getStringProperty("totalNumberOfPayloads")).isEqualTo("1");
            assertThat(sent.getBytes("payload_1")).isEqualTo(new byte[]{1, 2, 3});
            assertThat(sent.getStringProperty("payload_1_description")).isEqualTo("DELIVERY");
            verifyNoInteractions(attachmentRepository, fileStorageProvider);
        }

        @Test
        void should_send_a_business_message_which_has_no_evidence_list() throws Exception {
            var message = BusinessMessageTestFixtures.createOutboundMessage().toBuilder()
                                                     .transportedEvidences(null)
                                                     .build();
            givenTheStoredFiles(message);

            publisher.publish(message);

            assertThat(submitted().getStringProperty("totalNumberOfPayloads")).isEqualTo("3");
        }

        @Test
        void should_register_the_submission_of_an_evidence_message() {
            var message = EvidenceMessageTestFixtures.createDeliveryEvidenceMessage();

            publisher.publish(message);

            verify(registerTransportStep).execute(
                message,
                ConnectorMessageTransportStatus.SUBMITTED
            );
        }
    }

    @Nested
    @DisplayName("when the message cannot be sent")
    class WhenTheMessageCannotBeSent {
        @Test
        void should_register_a_failure_and_send_nothing_when_a_file_cannot_be_read() {
            var message = BusinessMessageTestFixtures.createOutboundMessage();
            when(fileStorageProvider.findByIdentifier(any()))
                .thenThrow(new IllegalStateException("storage down"));

            publisher.publish(message);

            var order = inOrder(registerTransportStep);
            order.verify(registerTransportStep)
                 .execute(message, ConnectorMessageTransportStatus.SUBMITTED);
            order.verify(registerTransportStep)
                 .execute(message, ConnectorMessageTransportStatus.FAILED);
            assertThat(broker.staysEmpty(GATEWAY_SUBMISSION)).isTrue();
        }

        @Test
        void should_register_a_failure_and_send_nothing_when_the_submission_cannot_be_registered() {
            var message = BusinessMessageTestFixtures.createOutboundMessage();
            when(registerTransportStep.execute(message, ConnectorMessageTransportStatus.SUBMITTED))
                .thenThrow(new IllegalStateException("database down"));

            publisher.publish(message);

            verify(registerTransportStep)
                .execute(message, ConnectorMessageTransportStatus.FAILED);
            assertThat(broker.staysEmpty(GATEWAY_SUBMISSION)).isTrue();
        }

        @Test
        void should_register_a_failure_without_failing_when_the_broker_is_not_available()
            throws Exception {
            var message = BusinessMessageTestFixtures.createOutboundMessage();
            broker.close();

            publisher.publish(message);

            var order = inOrder(registerTransportStep);
            order.verify(registerTransportStep)
                 .execute(message, ConnectorMessageTransportStatus.SUBMITTED);
            order.verify(registerTransportStep)
                 .execute(message, ConnectorMessageTransportStatus.FAILED);
        }

        @Test
        void should_register_a_failure_when_a_party_is_missing() {
            var as4Properties = ConnectorMessageAS4Properties.builder()
                                                             .originalSender("alice")
                                                             .finalRecipient("bob")
                                                             .build();
            var message = BusinessMessageTestFixtures.createOutboundMessage()
                                                     .toBuilder()
                                                     .as4Properties(as4Properties)
                                                     .build();

            publisher.publish(message);

            verify(registerTransportStep, times(1))
                .execute(eq(message), eq(ConnectorMessageTransportStatus.FAILED));
            assertThat(broker.staysEmpty(GATEWAY_SUBMISSION)).isTrue();
        }
    }
}
