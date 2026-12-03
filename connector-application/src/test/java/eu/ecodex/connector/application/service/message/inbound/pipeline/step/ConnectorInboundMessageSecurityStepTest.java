/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.message.inbound.pipeline.step;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.port.spi.ConnectorSecurityToolkit;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Unit tests for the {@code ConnectorInboundMessageSecurityStep}.
 */
@SuppressWarnings("DataFlowIssue")
@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorInboundMessageSecurityStep")
public class ConnectorInboundMessageSecurityStepTest {
    @Mock
    private ConnectorSecurityToolkit securityToolkit;

    @InjectMocks
    private ConnectorInboundMessageSecurityStep securityStep;

    @Test
    void should_validate_the_message_and_return_it_unchanged() {
        var inboundMessage = BusinessMessageTestFixtures.createInboundMessage();

        when(securityToolkit.validateMessage(any())).thenReturn(
            BusinessMessageTestFixtures.createValidatedInboundMessage()
        );

        var outputMessage = securityStep.execute(inboundMessage);

        assertThat(outputMessage).isNotEqualTo(inboundMessage);
        assertThat(outputMessage.attachments()).hasSize(2);
    }

    @Test
    void should_fail_when_the_message_is_null() {
        assertThatThrownBy(() -> securityStep.execute(null))
            .isInstanceOf(NullPointerException.class);
    }
}
