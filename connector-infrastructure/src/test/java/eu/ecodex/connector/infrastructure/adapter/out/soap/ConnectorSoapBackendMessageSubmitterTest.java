/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.soap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.domain.model.link.ConnectorBackendSubmissionMethod;
import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import eu.ecodex.connector.domain.transition.DomibsConnectorAcknowledgementType;
import eu.ecodex.connector.domain.transition.DomibusConnectorBackendDeliveryWebService;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageType;
import eu.ecodex.connector.infrastructure.helper.LegacyMessageHelper;
import eu.ecodex.connector.message.EvidenceMessageTestFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@SuppressWarnings("DataFlowIssue")
@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorSoapBackendMessageSubmitter")
class ConnectorSoapBackendMessageSubmitterTest {
    private static final String BACKEND_NAME = "alice";

    @Mock
    private ConnectorBackendDeliveryServiceClient backendServiceClient;
    @Mock
    private DomibusConnectorBackendDeliveryWebService deliveryWebService;
    @Mock
    private LegacyMessageHelper legacyMessageHelper;
    private final ConnectorMessage message = EvidenceMessageTestFixtures
        .createDeliveryEvidenceMessage()
        .toBuilder()
        .backendName(BACKEND_NAME)
        .build();

    private ConnectorSoapBackendMessageSubmitter submitter;

    @BeforeEach
    void setUp() {
        submitter = new ConnectorSoapBackendMessageSubmitter(
            backendServiceClient, legacyMessageHelper
        );
    }

    @Test
    void should_implement_the_soap_submission_method() {
        assertThat(submitter.method()).isEqualTo(ConnectorBackendSubmissionMethod.SOAP);
    }

    @Test
    void should_reject_a_null_message() {
        assertThatThrownBy(() -> submitter.submit(null))
            .isInstanceOf(NullPointerException.class);

        verifyNoInteractions(backendServiceClient, legacyMessageHelper);
    }

    @Test
    void should_deliver_the_converted_message_to_the_web_service_of_the_backend() {
        var backendMessage = mock(DomibusConnectorMessageType.class);
        var acknowledgement = acknowledgement(true, "backend-id", null);
        when(backendServiceClient.createClient(BACKEND_NAME)).thenReturn(deliveryWebService);
        when(legacyMessageHelper.convertMessage(message)).thenReturn(backendMessage);
        when(deliveryWebService.deliverMessage(backendMessage)).thenReturn(acknowledgement);

        var outcome = submitter.submit(message);

        assertThat(outcome.accepted()).isTrue();
        assertThat(outcome.backendIdentifier()).isEqualTo("backend-id");
        assertThat(outcome.resultMessage()).isNull();
        verify(deliveryWebService).deliverMessage(backendMessage);
    }

    @Test
    void should_report_the_rejection_of_the_backend() {
        when(backendServiceClient.createClient(BACKEND_NAME)).thenReturn(deliveryWebService);
        when(legacyMessageHelper.convertMessage(message))
            .thenReturn(mock(DomibusConnectorMessageType.class));
        var rejection = acknowledgement(false, null, "not accepted");
        when(deliveryWebService.deliverMessage(any())).thenReturn(rejection);

        var outcome = submitter.submit(message);

        assertThat(outcome.accepted()).isFalse();
        assertThat(outcome.backendIdentifier()).isNull();
        assertThat(outcome.resultMessage()).isEqualTo("not accepted");
    }

    @Test
    void should_fail_when_the_backend_client_cannot_be_created() {
        when(backendServiceClient.createClient(BACKEND_NAME))
            .thenThrow(new IllegalStateException("no endpoint"));

        assertThatThrownBy(() -> submitter.submit(message))
            .isInstanceOf(IllegalStateException.class);

        verifyNoInteractions(legacyMessageHelper, deliveryWebService);
    }

    @Test
    void should_fail_when_the_message_conversion_fails() {
        when(backendServiceClient.createClient(BACKEND_NAME)).thenReturn(deliveryWebService);
        when(legacyMessageHelper.convertMessage(message))
            .thenThrow(new IllegalArgumentException("cannot convert"));

        assertThatThrownBy(() -> submitter.submit(message))
            .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(deliveryWebService);
    }

    private DomibsConnectorAcknowledgementType acknowledgement(
        boolean result, String messageId, String resultMessage) {
        var acknowledgement = mock(DomibsConnectorAcknowledgementType.class);
        when(acknowledgement.isResult()).thenReturn(result);
        when(acknowledgement.getMessageId()).thenReturn(messageId);
        when(acknowledgement.getResultMessage()).thenReturn(resultMessage);
        return acknowledgement;
    }
}
