/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.message.outbound.pipeline;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.exception.linkpartner.ConnectorGatewaySubmissionException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageNotFoundException;
import eu.ecodex.connector.application.port.api.message.pipeline.ConnectorMessagePipeline;
import eu.ecodex.connector.application.port.api.message.pipeline.ConnectorMessageStep;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.domain.model.message.ConnectorEvidenceMessage;
import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import eu.ecodex.connector.message.EvidenceMessageTestFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for the {@code ConnectorOutboundMessagePipeline}.
 */
@SuppressWarnings("DataFlowIssue")

@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorOutboundMessagePipeline")
public class ConnectorOutboundMessagePipelineTest {
    @Mock
    private ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage> validationStep;
    @Mock
    private ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage> securityStep;
    @Mock
    private ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage> gatewayNameStep;
    @Mock
    private ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage> ebmsIdStep;
    @Mock
    private ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage> acceptanceStep;
    @Mock
    private ConnectorMessageStep<ConnectorBusinessMessage, ConnectorEvidenceMessage> confirmationStep;
    @Mock
    private ConnectorOutboundMessageRejectionService rejectionService;
    @Mock
    private ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage> rejectionGuardStep;
    @Mock
    private ConnectorMessageStep<ConnectorMessage, ConnectorMessage> linkSubmissionStep;

    private ConnectorMessagePipeline outboundMessagePipeline;

    @BeforeEach
    void setUp() {
        outboundMessagePipeline = new ConnectorOutboundMessagePipeline(
            rejectionGuardStep,
            validationStep,
            securityStep,
            gatewayNameStep,
            ebmsIdStep,
            acceptanceStep,
            confirmationStep,
            rejectionService,
            linkSubmissionStep
        );
    }

    @Nested
    @DisplayName("when processing succeeds")
    class WhenProcessingSucceeds {
        @Test
        void should_run_all_steps_and_submit_the_message() {
            var outboundMessage = BusinessMessageTestFixtures.createOutboundMessage();
            var confirmationMessage = EvidenceMessageTestFixtures.createConfirmedMessage();

            when(validationStep.execute(any())).thenReturn(outboundMessage);
            when(securityStep.execute(any())).thenReturn(outboundMessage);
            when(gatewayNameStep.execute(any())).thenReturn(outboundMessage);
            when(ebmsIdStep.execute(any())).thenReturn(outboundMessage);
            when(acceptanceStep.execute(any())).thenReturn(outboundMessage);
            when(confirmationStep.execute(any())).thenReturn(confirmationMessage);
            when(linkSubmissionStep.execute(any())).thenReturn(outboundMessage);

            outboundMessagePipeline.process(outboundMessage);

            verify(validationStep).execute(outboundMessage);
            verify(securityStep).execute(outboundMessage);
            verify(gatewayNameStep).execute(outboundMessage);
            verify(acceptanceStep).execute(outboundMessage);
            verify(confirmationStep).execute(outboundMessage);
            verify(linkSubmissionStep).execute(confirmationMessage);
            verify(linkSubmissionStep).execute(outboundMessage);
        }
    }

    @Nested
    @DisplayName("when processing fails")
    class WhenProcessingFails {
        @Test
        void should_send_a_rejection_evidence_and_fail_when_a_security_error_occurs() {
            var outboundMessage = BusinessMessageTestFixtures.createOutboundMessage();

            when(validationStep.execute(any())).thenReturn(outboundMessage);
            doThrow(RuntimeException.class).when(securityStep).execute(any());

            assertThatThrownBy(() -> outboundMessagePipeline.process(outboundMessage))
                .isInstanceOf(ConnectorGatewaySubmissionException.class);

            verify(validationStep).execute(outboundMessage);
            verify(securityStep).execute(outboundMessage);
            verify(gatewayNameStep, never()).execute(outboundMessage);
            verify(acceptanceStep, never()).execute(outboundMessage);
            verify(confirmationStep, never()).execute(outboundMessage);
            verify(rejectionService).reject(outboundMessage);
            verify(linkSubmissionStep, never()).execute(any());
        }

        @Test
        void should_process_the_message_again_without_rejecting_it_when_it_is_not_stored_yet() {
            var outboundMessage = BusinessMessageTestFixtures.createOutboundMessage();

            when(validationStep.execute(any())).thenReturn(outboundMessage);
            doThrow(new ConnectorMessageNotFoundException("not stored yet"))
                .when(securityStep).execute(any());

            assertThatThrownBy(() -> outboundMessagePipeline.process(outboundMessage))
                .isInstanceOf(ConnectorMessageNotFoundException.class);

            verify(rejectionService, never()).reject(any());
            verify(gatewayNameStep, never()).execute(any());
            verify(linkSubmissionStep, never()).execute(any());
        }

        @Test
        void should_send_the_rejection_when_the_gateway_submission_fails() {
            var outboundMessage = BusinessMessageTestFixtures.createOutboundMessage();

            when(validationStep.execute(any())).thenReturn(outboundMessage);
            when(securityStep.execute(any())).thenReturn(outboundMessage);
            when(gatewayNameStep.execute(any())).thenReturn(outboundMessage);
            when(ebmsIdStep.execute(any())).thenReturn(outboundMessage);
            when(acceptanceStep.execute(any())).thenReturn(outboundMessage);
            doThrow(RuntimeException.class).when(linkSubmissionStep).execute(any());

            assertThatThrownBy(() -> outboundMessagePipeline.process(outboundMessage))
                .isInstanceOf(ConnectorGatewaySubmissionException.class);

            verify(rejectionService).reject(outboundMessage);
        }

        @Test
        void should_fail_with_the_original_error_when_the_rejection_cannot_be_sent() {
            var outboundMessage = BusinessMessageTestFixtures.createOutboundMessage();

            when(validationStep.execute(any())).thenReturn(outboundMessage);
            doThrow(new IllegalStateException("security failed"))
                .when(securityStep).execute(any());
            doThrow(new IllegalArgumentException("rejection failed"))
                .when(rejectionService).reject(any());

            assertThatThrownBy(() -> outboundMessagePipeline.process(outboundMessage))
                .isInstanceOf(ConnectorGatewaySubmissionException.class)
                .hasCauseInstanceOf(IllegalStateException.class);
            verify(rejectionService).reject(outboundMessage);
        }

        @Test
        void should_not_process_nor_reject_again_a_message_which_was_already_rejected() {
            var outboundMessage = BusinessMessageTestFixtures.createOutboundMessage();

            doThrow(new ConnectorGatewaySubmissionException("already rejected", null))
                .when(rejectionGuardStep).execute(outboundMessage);

            assertThatThrownBy(() -> outboundMessagePipeline.process(outboundMessage))
                .isInstanceOf(ConnectorGatewaySubmissionException.class);

            verify(validationStep, never()).execute(any());
            verify(rejectionService, never()).reject(any());
            verify(linkSubmissionStep, never()).execute(any());
        }

        @Test
        void should_fail_when_the_message_is_null() {
            assertThatThrownBy(() -> outboundMessagePipeline.process(null))
                .isInstanceOf(NullPointerException.class);
        }
    }
}
