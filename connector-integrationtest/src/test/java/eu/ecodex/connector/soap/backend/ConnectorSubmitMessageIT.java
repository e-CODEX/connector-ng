/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.soap.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import eu.ecodex.connector.SoapMessageSubmitTestFixtures;
import eu.ecodex.connector.WithProcessingModeTruststore;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageRepository;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageTransportStepRepository;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessageStatus;
import eu.ecodex.connector.domain.transition.DomibusConnectorBackendWebService;
import eu.ecodex.connector.soap.AbstractSoapBackendServiceTest;
import jakarta.jms.MapMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;

@DisplayName("ConnectorSubmitMessageIT SOAP")
@WithoutDefaultBusinessDomain
public class ConnectorSubmitMessageIT extends AbstractSoapBackendServiceTest {
    @LocalServerPort
    private int port;

    @Autowired
    private ConnectorMessageRepository messageRepository;
    @Autowired
    private ConnectorMessageTransportStepRepository transportStepRepository;

    private DomibusConnectorBackendWebService soapClient;

    @BeforeEach
    void setUp() {
        soapClient = createClient(port);
    }

    @Test
    @WithProcessingModeTruststore
    void should_submit_outbound_message_via_soap() {
        var message = SoapMessageSubmitTestFixtures.createBackendToConnectorMessage();

        var ack = soapClient.submitMessage(message);

        assertThat(ack).isNotNull();
        assertThat(ack.isResult()).isTrue();
        assertThat(ack.getMessageId()).isNotBlank();
    }

    @Test
    @WithProcessingModeTruststore
    void should_submit_the_message_to_the_gateway_when_a_backend_sends_it() {
        var message = SoapMessageSubmitTestFixtures.createBackendToConnectorMessage();

        var ack = soapClient.submitMessage(message);

        assertThat(receive(queueProperties.gatewaySubmissionQueue()))
            .isInstanceOf(MapMessage.class);
        await().atMost(PROCESSING_TIMEOUT).ignoreExceptions().untilAsserted(() -> {
            assertThat(messageRepository.findByIdentifier(ack.getMessageId()).status())
                .isEqualTo(ConnectorBusinessMessageStatus.SUBMITTED);
            assertThat(transportStepRepository.findReadyToDownloadTransportStepsIds(
                "backend_alice")).isNotEmpty();
        });
    }

    @Test
    @WithProcessingModeTruststore
    void should_submit_soap_outbound_message_without_attachment() {
        var message =
            SoapMessageSubmitTestFixtures.createBackendToConnectorMessageWithoutAttachment();

        var ack = soapClient.submitMessage(message);

        assertThat(ack).isNotNull();
        assertThat(ack.isResult()).isTrue();
        assertThat(ack.getMessageId()).isNotBlank();
    }
}
