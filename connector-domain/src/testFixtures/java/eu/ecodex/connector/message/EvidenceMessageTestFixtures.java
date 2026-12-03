/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.message;

import eu.ecodex.connector.businessdomain.BusinessDomainTestFixtures;
import eu.ecodex.connector.domain.ConnectorDefaults;
import eu.ecodex.connector.domain.model.message.ConnectorEvidenceMessage;
import eu.ecodex.connector.domain.model.message.ConnectorMessageDirection;
import eu.ecodex.connector.evidence.EvidenceTestFixtures;
import eu.ecodex.connector.link.LinkPartnerTestFixtures;
import java.util.List;

/**
 * Builds the evidence messages used by the tests, one for each type of evidence.
 */
public final class EvidenceMessageTestFixtures {
    private EvidenceMessageTestFixtures() {
    }

    public static ConnectorEvidenceMessage createSubmissionAcceptanceEvidenceMessage() {
        var evidence = EvidenceTestFixtures.createSubmissionAcceptanceEvidence();

        return backendToGatewayMessage()
            .transportedEvidences(List.of(evidence))
            .build();
    }

    public static ConnectorEvidenceMessage createRelayREMMDAcceptanceEvidenceMessage() {
        var evidence = EvidenceTestFixtures.createRelayREMMDAcceptanceEvidence();

        return backendToGatewayMessage()
            .transportedEvidences(List.of(evidence))
            .build();
    }

    public static ConnectorEvidenceMessage createRelayREMMDRejectionEvidenceMessage() {
        var evidence = EvidenceTestFixtures.createRelayREMMDRejectionEvidence();

        return backendToGatewayMessage()
            .transportedEvidences(List.of(evidence))
            .build();
    }

    public static ConnectorEvidenceMessage createNonDeliveryEvidenceMessage() {
        var evidence = EvidenceTestFixtures.createNonDeliveryEvidence();

        return backendToGatewayMessage()
            .transportedEvidences(List.of(evidence))
            .build();
    }

    public static ConnectorEvidenceMessage createDeliveryEvidenceMessage() {
        var evidence = EvidenceTestFixtures.createDeliveryEvidence();

        return backendToGatewayMessage()
            .transportedEvidences(List.of(evidence))
            .build();
    }

    public static ConnectorEvidenceMessage createEvidenceTriggerMessage() {
        var evidence = EvidenceTestFixtures.createEvidenceTrigger();

        return backendToGatewayMessage()
            .transportedEvidences(List.of(evidence))
            .build();
    }

    public static ConnectorEvidenceMessage createRejectedMessage() {
        var evidence = EvidenceTestFixtures.createSubmissionRejectionEvidence();

        return backendToGatewayMessage()
            .transportedEvidences(List.of(evidence))
            .build();
    }

    public static ConnectorEvidenceMessage createConfirmedMessage() {
        var evidence = EvidenceTestFixtures.createSubmissionAcceptanceEvidence();

        return backendToGatewayMessage()
            .transportedEvidences(List.of(evidence))
            .build();
    }

    private static ConnectorEvidenceMessage.ConnectorEvidenceMessageBuilder
        backendToGatewayMessage() {
        return ConnectorEvidenceMessage
            .builder()
            .businessDomainIdentifier(
                BusinessDomainTestFixtures.createDefaultBusinessDomain()
                                          .identifier()
            )
            .identifier(BusinessMessageTestFixtures.MESSAGE_IDENTIFIER)
            .backendMessageIdentifier(BusinessMessageTestFixtures.BACKEND_MESSAGE_IDENTIFIER)
            .backendName(LinkPartnerTestFixtures.ALICE_BACKEND_NAME)
            .gatewayName(ConnectorDefaults.DEFAULT_GATEWAY_NAME)
            .as4Properties(AS4PropertiesTestFixtures.defaultAS4Properties().build())
            .direction(ConnectorMessageDirection.BACKEND_TO_GATEWAY)
            .transportedEvidences(List.of());
    }
}
