/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.message.outbound.pipeline.step;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.exception.linkpartner.ConnectorGatewaySubmissionException;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageRepository;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for the {@code ConnectorOutboundMessageRejectionGuardStep}.
 */
@ExtendWith(MockitoExtension.class)
class ConnectorOutboundMessageRejectionGuardStepTest {
    @Mock
    private ConnectorMessageRepository messageRepository;

    private ConnectorOutboundMessageRejectionGuardStep step;

    @BeforeEach
    void setUp() {
        step = new ConnectorOutboundMessageRejectionGuardStep(messageRepository);
    }

    @Test
    void should_let_a_message_which_is_not_rejected_through() {
        var message = BusinessMessageTestFixtures.createOutboundMessage();
        when(messageRepository.findByIdentifier(message.identifier())).thenReturn(message);

        assertThat(step.execute(message)).isSameAs(message);
    }

    @Test
    void should_let_a_message_which_is_not_stored_yet_through() {
        var message = BusinessMessageTestFixtures.createOutboundMessage();

        assertThat(step.execute(message)).isSameAs(message);
    }

    @Test
    void should_refuse_a_message_which_was_already_rejected() {
        var message = BusinessMessageTestFixtures.createOutboundMessage();
        var rejected = message.toBuilder().rejectedAt(Instant.now()).build();
        when(messageRepository.findByIdentifier(message.identifier())).thenReturn(rejected);

        assertThatThrownBy(() -> step.execute(message))
            .isInstanceOf(ConnectorGatewaySubmissionException.class);
    }

    @Test
    void should_fail_when_the_message_is_null() {
        assertThatThrownBy(() -> step.execute(null))
            .isInstanceOf(NullPointerException.class);
    }
}
