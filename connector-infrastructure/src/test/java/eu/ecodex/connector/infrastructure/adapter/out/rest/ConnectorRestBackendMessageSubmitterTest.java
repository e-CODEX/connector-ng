/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.exception.message.ConnectorBackendDeliveryException;
import eu.ecodex.connector.application.port.spi.message.ConnectorBackendSubmissionOutcome;
import eu.ecodex.connector.domain.model.link.ConnectorBackendSubmissionMethod;
import eu.ecodex.connector.message.EvidenceMessageTestFixtures;
import eu.ecodex.connector.rest.api.dto.ConnectorBackendDeliveryOutcome;
import eu.ecodex.connector.rest.api.dto.ConnectorBackendDeliveryResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ConnectorRestBackendMessageSubmitterTest {
    @Mock
    private ConnectorBackendDeliveryRestClient backendDeliveryRestClient;

    @InjectMocks
    private ConnectorRestBackendMessageSubmitter restBackendMessageSubmitter;

    @Test
    void method_should_return_REST() {
        assertThat(restBackendMessageSubmitter.method()).isEqualTo(
            ConnectorBackendSubmissionMethod.REST);
    }

    @Test
    void submit_should_deliver_message_to_the_link_partner_using_rest_client_when_message_is_accepted() {
        // Given
        var message = EvidenceMessageTestFixtures
            .createDeliveryEvidenceMessage()
            .toBuilder()
            .backendName("backendName")
            .build();
        var ack = ConnectorBackendDeliveryResponse.builder()
            .backendIdentifier("backendIdentifier")
            .outcome(ConnectorBackendDeliveryOutcome.ACCEPTED)
            .build();
        when(backendDeliveryRestClient.deliverMessage(any())).thenReturn(ack);

        // When
        var deliveryOutcome = restBackendMessageSubmitter.submit(message);

        // Then
        var expected = ConnectorBackendSubmissionOutcome.builder()
            .accepted(true)
            .backendIdentifier("backendIdentifier")
            .build();

        assertThat(deliveryOutcome).isNotNull();
        assertThat(deliveryOutcome).isEqualTo(expected);
        verify(backendDeliveryRestClient).deliverMessage(message);
        verifyNoMoreInteractions(backendDeliveryRestClient);
    }

    @Test
    void submit_should_deliver_message_to_the_link_partner_using_rest_client_when_message_is_rejected() {
        // Given
        var message = EvidenceMessageTestFixtures
            .createDeliveryEvidenceMessage()
            .toBuilder()
            .backendName("backendName")
            .build();
        var ack = ConnectorBackendDeliveryResponse.builder()
            .backendIdentifier("backendIdentifier")
            .outcome(ConnectorBackendDeliveryOutcome.REJECTED)
            .resultMessage("unknown message type")
            .build();
        when(backendDeliveryRestClient.deliverMessage(any())).thenReturn(ack);

        // When
        var deliveryOutcome = restBackendMessageSubmitter.submit(message);

        // Then
        var expected = ConnectorBackendSubmissionOutcome.builder()
            .accepted(false)
            .backendIdentifier("backendIdentifier")
            .resultMessage("unknown message type")
            .build();

        assertThat(deliveryOutcome).isNotNull();
        assertThat(deliveryOutcome).isEqualTo(expected);
        verify(backendDeliveryRestClient).deliverMessage(message);
        verifyNoMoreInteractions(backendDeliveryRestClient);
    }

    @Test
    void should_fail_to_deliver_message_when_the_backend_client_cannot_be_reached() {
        // Given
        var message = EvidenceMessageTestFixtures
            .createDeliveryEvidenceMessage()
            .toBuilder()
            .backendName("backendName")
            .build();

        when(backendDeliveryRestClient.deliverMessage(message))
            .thenThrow(new ConnectorBackendDeliveryException("Backend no reachable"));

        // When
        // Then
        assertThatThrownBy(() -> restBackendMessageSubmitter.submit(message))
            .isInstanceOf(ConnectorBackendDeliveryException.class);

        verifyNoMoreInteractions(backendDeliveryRestClient);
    }
}