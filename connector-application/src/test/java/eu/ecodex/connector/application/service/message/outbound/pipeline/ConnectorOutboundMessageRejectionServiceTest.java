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

import eu.ecodex.connector.application.port.api.message.pipeline.ConnectorMessageStep;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.domain.model.message.ConnectorEvidenceMessage;
import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import eu.ecodex.connector.message.EvidenceMessageTestFixtures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@ExtendWith(MockitoExtension.class)
class ConnectorOutboundMessageRejectionServiceTest {
    @Mock
    private ConnectorMessageStep<ConnectorBusinessMessage, ConnectorEvidenceMessage> rejectionStep;
    @Mock
    private ConnectorMessageStep<ConnectorMessage, ConnectorMessage> linkSubmissionStep;

    private ConnectorOutboundMessageRejectionService service;

    @BeforeEach
    void setUp() {
        service = new ConnectorOutboundMessageRejectionService(rejectionStep, linkSubmissionStep);
    }

    @Test
    void should_create_the_rejection_and_send_it_to_the_backend() {
        // Given
        var message = BusinessMessageTestFixtures.createOutboundMessage();
        var rejection = EvidenceMessageTestFixtures.createRejectedMessage();
        when(rejectionStep.execute(message)).thenReturn(rejection);

        // When
        service.reject(message);

        // Then
        verify(linkSubmissionStep).execute(rejection);
    }

    @Test
    void should_send_nothing_when_the_rejection_cannot_be_created() {
        // Given
        var message = BusinessMessageTestFixtures.createOutboundMessage();
        doThrow(new IllegalStateException("boom")).when(rejectionStep).execute(any());

        // When / Then
        assertThatThrownBy(() -> service.reject(message))
            .isInstanceOf(IllegalStateException.class);
        verify(linkSubmissionStep, never()).execute(any());
    }

    @Test
    void should_run_in_a_new_transaction() throws Exception {
        var method = ConnectorOutboundMessageRejectionService.class
            .getMethod("reject", ConnectorBusinessMessage.class);

        assertThat(method.getAnnotation(Transactional.class).propagation())
            .isEqualTo(Propagation.REQUIRES_NEW);
    }
}
