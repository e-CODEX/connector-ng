/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import eu.ecodex.connector.AbstractBackendPushIntegrationTest;
import eu.ecodex.connector.OutboundMessageParts;
import eu.ecodex.connector.WithProcessingModeTruststore;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageRepository;
import eu.ecodex.connector.application.service.message.ConnectorEvidenceMessageCreatorService;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessageStatus;
import eu.ecodex.connector.domain.model.message.ConnectorMessageDirection;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorEvidenceType;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorMessageEvidence;
import jakarta.jms.JMSException;
import jakarta.jms.MapMessage;
import jakarta.jms.TextMessage;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

/**
 * The messages which the gateway sends to the connector. The message of the connector which the
 * gateway received is sent back as an incoming message: it is a valid one, with its container, its
 * token and its evidence, as the connector of another party would have sent it.
 */
@DisplayName("ConnectorJmsGatewayMessageListener")
@WithoutDefaultBusinessDomain
public class ConnectorJmsGatewayMessageListenerIT extends AbstractBackendPushIntegrationTest {
    private static final String DEAD_LETTER_QUEUE = "ActiveMQ.DLQ";

    @Autowired
    private ConnectorMessageRepository messageRepository;

    static Stream<Arguments> invalidMessages() {
        return Stream.of(
            invalid(
                "the message type is not an incoming message",
                m -> m.properties.put("messageType", "submitMessage")
            ),
            invalid(
                "the message identifier is blank",
                m -> m.properties.put("messageId", " ")
            ),
            invalid(
                "the message has no payload",
                m -> m.properties.put("totalNumberOfPayloads", 0)
            ),
            invalid(
                "the sender party is missing",
                m -> m.properties.remove("fromPartyId")
            ),
            invalid(
                "the receiver role is missing",
                m -> m.properties.remove("toRole")
            ),
            invalid(
                "a payload has no description",
                m -> m.properties.remove("payload_1_description")
            ),
            invalid(
                "no evidence is transported",
                m -> m.properties.put("payload_1_description", "messageContent")
            )
        );
    }

    private static Arguments invalid(String name, Consumer<GatewayMessage> corruption) {
        return Arguments.of(name, corruption);
    }

    private static String getStringProperty(MapMessage message, String name) {
        try {
            return message.getStringProperty(name);
        } catch (JMSException e) {
            throw new IllegalStateException(e);
        }
    }

    @Test
    @WithProcessingModeTruststore
    void should_deliver_an_incoming_business_message_to_the_backend() {
        var incoming = incomingBusinessMessage("EPO", "Form_A");

        send(incoming);

        await().atMost(PROCESSING_TIMEOUT).ignoreExceptions().untilAsserted(() -> {
            var message = messageRepository.findByEbmsMessageIdentifierAndDirection(
                incoming.ebmsIdentifier(), ConnectorMessageDirection.GATEWAY_TO_BACKEND
            );
            assertThat(message.status()).isEqualTo(ConnectorBusinessMessageStatus.DELIVERED);
            assertThat(message.backendName()).isEqualTo("backend_alice");
            assertThat(message.businessContent().xmlContent()).isNotNull();
            assertThat(BACKEND.getLogs())
                .contains("Delivered BUSINESS message, EBMS ID: " + incoming.ebmsIdentifier());
        });
    }

    @Test
    @WithProcessingModeTruststore
    void should_deliver_an_incoming_test_message_without_sending_it_to_the_backend() {
        var incoming = incomingBusinessMessage("Connector-TEST", "ConTest_Form");

        send(incoming);

        // it is a Connector2Connector test message: it is delivered by the connector itself, and
        // then resolved by its delivery evidence
        await().atMost(PROCESSING_TIMEOUT).ignoreExceptions()
               .untilAsserted(() -> assertThat(
                   messageRepository.findByEbmsMessageIdentifierAndDirection(
                                        incoming.ebmsIdentifier(),
                                        ConnectorMessageDirection.GATEWAY_TO_BACKEND
                                    )
                                    .deliveredToLinkPartnerAt()).isNotNull());
        assertThat(BACKEND.getLogs()).doesNotContain(incoming.ebmsIdentifier());
    }

    @Test
    @WithProcessingModeTruststore
    void should_send_the_delivery_evidence_of_an_incoming_test_message_to_the_gateway() {
        var incoming = incomingBusinessMessage("Connector-TEST", "ConTest_Form");

        send(incoming);

        // no backend confirms the delivery of a test message, so the connector triggers it, and
        // the evidence is sent to the gateway, to the sender of the test message
        var answers = new ArrayList<MapMessage>();
        await().atMost(PROCESSING_TIMEOUT).untilAsserted(() -> {
            var answer = (MapMessage) receive(
                queueProperties.gatewaySubmissionQueue(),
                Duration.ofSeconds(1)
            );
            if (answer != null) {
                answers.add(answer);
            }
            assertThat(answers).anySatisfy(message -> {
                assertThat(message.getStringProperty("refToMessageId"))
                    .isEqualTo(incoming.ebmsIdentifier());
                assertThat(message.getStringProperty("payload_1_description"))
                    .isEqualTo("DELIVERY");
            });
        });
    }

    @Test
    @WithProcessingModeTruststore
    void should_answer_an_incoming_business_message_with_an_evidence_for_the_gateway()
        throws Exception {
        var incoming = incomingBusinessMessage("EPO", "Form_A");

        send(incoming);

        var answer = (MapMessage) receive(queueProperties.gatewaySubmissionQueue());
        assertThat(answer).isNotNull();
        assertThat(answer.getStringProperty("refToMessageId"))
            .isEqualTo(incoming.ebmsIdentifier());
        // the answer goes back to the sender of the incoming message
        assertThat(answer.getStringProperty("toPartyId")).isEqualTo("RE");
        assertThat(answer.getStringProperty("fromPartyId")).isEqualTo("BL");
    }

    @Test
    @WithProcessingModeTruststore
    void should_confirm_the_message_when_the_gateway_delivers_its_delivery_evidence() {
        var ebmsIdentifier = submitOutboundMessageAndAwaitItsEvidence();

        send(incomingEvidence("DELIVERY", ebmsIdentifier));

        // the confirmed message is resolved, so its attachments are cleaned up and it is deleted
        awaitEvidenceOfOutboundMessage(
            ebmsIdentifier, ConnectorEvidenceType.DELIVERY, message -> {
                assertThat(message.confirmedAt()).isNotNull();
                assertThat(message.deletedAt()).isNotNull();
                assertThat(message.status()).isEqualTo(ConnectorBusinessMessageStatus.DELETED);
            }
        );
    }

    @Test
    @WithProcessingModeTruststore
    void should_mark_the_message_as_received_when_the_gateway_delivers_a_relay_acceptance() {
        var ebmsIdentifier = submitOutboundMessageAndAwaitItsEvidence();

        send(incomingEvidence("RELAY_REMMD_ACCEPTANCE", ebmsIdentifier));

        awaitEvidenceOfOutboundMessage(
            ebmsIdentifier, ConnectorEvidenceType.RELAY_REMMD_ACCEPTANCE,
            message -> assertThat(message.status())
                .isEqualTo(ConnectorBusinessMessageStatus.RECEIVED_BY_OPPOSITE_CONNECTOR)
        );
    }

    @Test
    @WithProcessingModeTruststore
    void should_reject_the_message_when_the_gateway_delivers_a_relay_rejection() {
        var ebmsIdentifier = submitOutboundMessageAndAwaitItsEvidence();

        send(incomingEvidence("RELAY_REMMD_REJECTION", ebmsIdentifier));

        // the rejected message is resolved too
        awaitEvidenceOfOutboundMessage(
            ebmsIdentifier, ConnectorEvidenceType.RELAY_REMMD_REJECTION, message -> {
                assertThat(message.rejectedAt()).isNotNull();
                assertThat(message.deletedAt()).isNotNull();
                assertThat(message.status()).isEqualTo(ConnectorBusinessMessageStatus.DELETED);
            }
        );
    }

    @Test
    @WithProcessingModeTruststore
    void should_dead_letter_an_evidence_which_refers_to_no_known_message() throws Exception {
        send(incomingEvidence("DELIVERY", "unknown@gateway.example"));

        // the processor warns that it forwards the evidence without updating a message, but it
        // has no backend to forward it to, so the evidence ends in the dead letter queue
        var deadLettered = receive(DEAD_LETTER_QUEUE);

        assertThat(deadLettered).isInstanceOf(TextMessage.class);
        assertThat(((TextMessage) deadLettered).getText()).contains("unknown@gateway.example");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidMessages")
    void should_dead_letter_an_invalid_message(String name, Consumer<GatewayMessage> corruption) {
        var message = minimalIncomingMessage();
        corruption.accept(message);

        send(message);

        assertThat(receive(DEAD_LETTER_QUEUE)).isInstanceOf(MapMessage.class);
        assertThat(receive(queueProperties.gatewayReceptionQueue(), Duration.ofSeconds(1)))
            .isNull();
    }

    /**
     * Submits an outbound message and takes it from the queue of the gateway, as the gateway
     * would.
     */
    private MapMessage submitOutboundMessage() {
        apiClient.post()
                 .uri("/api/v1/messages/outbound")
                 .headers(asBackend())
                 .contentType(MediaType.MULTIPART_FORM_DATA)
                 .body(OutboundMessageParts.build(null, false))
                 .exchange()
                 .expectStatus().isCreated();
        var submitted = (MapMessage) receive(queueProperties.gatewaySubmissionQueue());
        assertThat(submitted).isNotNull();
        return submitted;
    }

    /**
     * The message which the gateway received from the connector, turned into a message of the given
     * service and action sent by another party to this connector.
     */
    private GatewayMessage incomingBusinessMessage(String service, String action) {
        var submitted = submitOutboundMessage();

        try {
            var message = new GatewayMessage();
            for (var names = submitted.getPropertyNames(); names.hasMoreElements(); ) {
                var name = (String) names.nextElement();
                message.properties.put(name, submitted.getObjectProperty(name));
            }
            for (var i = 1; i <= submitted.getIntProperty("totalNumberOfPayloads"); i++) {
                message.payloads.put("payload_" + i, submitted.getBytes("payload_" + i));
            }
            message.properties.put("messageType", "incomingMessage");
            message.properties.put("messageId", UUID.randomUUID() + "@gateway.example");
            message.properties.put("service", service);
            message.properties.put("action", action);
            // it comes from the other party, to this one
            message.properties.put("fromPartyId", "RE");
            message.properties.put("toPartyId", "BL");
            return message;
        } catch (JMSException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Submits an outbound message, and waits until the evidence of its submission is delivered to
     * the backend, so that nothing else is processed for it.
     *
     * @return the ebMS identifier of the message, as the gateway received it
     */
    private String submitOutboundMessageAndAwaitItsEvidence() {
        var ebmsIdentifier = getStringProperty(submitOutboundMessage(), "messageId");
        await().atMost(PROCESSING_TIMEOUT).ignoreExceptions()
               .untilAsserted(() ->
                                  assertThat(
                                      outboundMessage(ebmsIdentifier).evidences())
                                      .singleElement()
                                      .satisfies(evidence ->
                                                     assertThat(
                                                         evidence.deliveredToLinkPartnerAt())
                                                         .isNotNull()));
        return ebmsIdentifier;
    }

    /**
     * Waits until the evidence is applied to the outbound message, which then meets the
     * expectation, and the backend has received the evidence.
     */
    private void awaitEvidenceOfOutboundMessage(
        String ebmsIdentifier,
        ConnectorEvidenceType type,
        Consumer<ConnectorBusinessMessage> expectation) {
        await().atMost(PROCESSING_TIMEOUT).ignoreExceptions().untilAsserted(() -> {
            var message = outboundMessage(ebmsIdentifier);
            expectation.accept(message);
            assertThat(message.evidences()).extracting(ConnectorMessageEvidence::type)
                                           .contains(
                                               ConnectorEvidenceType.SUBMISSION_ACCEPTANCE,
                                               type
                                           );
            assertThat(BACKEND.getLogs()).contains("Delivered EVIDENCE (" + type + ")");
        });
    }

    private ConnectorBusinessMessage outboundMessage(String ebmsIdentifier) {
        return messageRepository.findByEbmsMessageIdentifierAndDirection(
            ebmsIdentifier, ConnectorMessageDirection.BACKEND_TO_GATEWAY
        );
    }

    /**
     * The evidence which the other party sends back for a message of this connector.
     */
    private GatewayMessage incomingEvidence(String type, String referencedEbmsIdentifier) {
        var message = minimalIncomingMessage();
        // the action of an evidence is the one of its type
        message.properties.put(
            "action", ConnectorEvidenceMessageCreatorService
                .getEvidenceAction(ConnectorEvidenceType.valueOf(type)).name()
        );
        message.properties.put("payload_1_description", type);
        message.properties.put("refToMessageId", referencedEbmsIdentifier);

        return message;
    }

    /**
     * An incoming evidence message: the header checks fail before anything else is read.
     */
    private GatewayMessage minimalIncomingMessage() {
        var message = new GatewayMessage();
        message.properties.putAll(Map.of(
            "messageType", "incomingMessage",
            "messageId", UUID.randomUUID() + "@gateway.example",
            "totalNumberOfPayloads", 1,
            "service", "Connector-TEST",
            "serviceType", "urn:e-codex:services:",
            "action", "ConTest_Form",
            "fromPartyId", "RE",
            "toPartyId", "BL"
        ));
        message.properties.putAll(Map.of(
            "fromPartyType", "urn:oasis:names:tc:ebcore:partyid-type:ecodex",
            "toPartyType", "urn:oasis:names:tc:ebcore:partyid-type:ecodex",
            "fromRole", "GW",
            "toRole", "GW",
            "payload_1_description", "SUBMISSION_ACCEPTANCE"
        ));
        message.payloads.put("payload_1", "<evidence/>".getBytes());
        return message;
    }

    private void send(GatewayMessage message) {
        jmsTemplate.send(
            queueProperties.gatewayReceptionQueue(), session -> {
                var mapMessage = session.createMapMessage();
                for (var property : message.properties.entrySet()) {
                    mapMessage.setObjectProperty(property.getKey(), property.getValue());
                }
                for (var payload : message.payloads.entrySet()) {
                    mapMessage.setBytes(payload.getKey(), payload.getValue());
                }
                return mapMessage;
            }
        );
    }

    /**
     * What the gateway sends, as plain data: a JMS message is created by a session when it is
     * sent.
     */
    private static final class GatewayMessage {
        private final Map<String, Object> properties = new HashMap<>();
        private final Map<String, byte[]> payloads = new HashMap<>();

        String ebmsIdentifier() {
            return (String) properties.get("messageId");
        }
    }
}
