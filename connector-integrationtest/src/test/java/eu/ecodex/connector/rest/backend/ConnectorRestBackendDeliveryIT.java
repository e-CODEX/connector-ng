/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.backend;

import static org.assertj.core.api.Assertions.assertThat;

import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.domain.ConnectorDefaults;
import eu.ecodex.connector.domain.model.businessdomain.ConnectorBusinessDomainIdentifier;
import eu.ecodex.connector.domain.model.link.ConnectorBackendSubmissionMethod;
import eu.ecodex.connector.domain.model.message.ConnectorEvidenceMessage;
import eu.ecodex.connector.domain.model.message.ConnectorMessageAS4Properties;
import eu.ecodex.connector.domain.model.message.ConnectorMessageDirection;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorEvidenceType;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorMessageEvidence;
import eu.ecodex.connector.domain.model.pmode.ConnectorProcessingModeAction;
import eu.ecodex.connector.domain.model.pmode.ConnectorProcessingModeParty;
import eu.ecodex.connector.domain.model.pmode.ConnectorProcessingModeService;
import eu.ecodex.connector.fixture.WithMessageAs4Properties;
import eu.ecodex.connector.infrastructure.adapter.out.rest.ConnectorRestBackendMessageSubmitter;
import eu.ecodex.connector.rest.AbstractRestBackendPushIntegrationTest;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;


@WithoutDefaultBusinessDomain
public class ConnectorRestBackendDeliveryIT extends AbstractRestBackendPushIntegrationTest {
    @Autowired
    private ConnectorRestBackendMessageSubmitter restBackendMessageSubmitter;

    public static ConnectorMessageAS4Properties defaultAS4Properties() {
        return ConnectorMessageAS4Properties.builder()
            .conversationIdentifier(UUID.randomUUID().toString())
            .ebmsMessageIdentifier(UUID.randomUUID().toString())
            .originalSender("alice")
            .finalRecipient("bob")
            .fromParty(ConnectorProcessingModeParty.builder().build())
            .toParty(ConnectorProcessingModeParty.builder().build())
            .service(ConnectorProcessingModeService.builder().build())
            .action(ConnectorProcessingModeAction.builder().build())
            .build();
    }

    @Test
    @WithMessageAs4Properties
    void should_deliver_message_to_backend_of_partner() {
        // Given
        var message = ConnectorEvidenceMessage.builder()
            .businessDomainIdentifier(ConnectorBusinessDomainIdentifier.builder().build())
            .identifier(UUID.randomUUID().toString())
            .backendMessageIdentifier(null)
            .backendName("backend_alice")
            .gatewayName(ConnectorDefaults.DEFAULT_GATEWAY_NAME)
            .as4Properties(defaultAS4Properties())
            .direction(ConnectorMessageDirection.GATEWAY_TO_BACKEND)
            .transportedEvidences(List.of(ConnectorMessageEvidence.builder()
                .uuid("12345678-1234-1234-1234-123456789012")
                .type(ConnectorEvidenceType.SUBMISSION_ACCEPTANCE)
                .content(new byte[] {1, 2, 3})
                .build()))
            .build();

        // When
        var submissionOutcome = restBackendMessageSubmitter.submit(message);

        // Then
        assertThat(submissionOutcome).isNotNull();
        assertThat(submissionOutcome.accepted()).isTrue();
        assertThat(submissionOutcome.backendIdentifier()).isNotNull();
        assertThat(BACKEND.getSubmissionMethod()).isEqualTo(ConnectorBackendSubmissionMethod.REST);
        assertThat(BACKEND.getDeliveryAddress()).contains("/api/v1/messages/delivery");
    }
}
