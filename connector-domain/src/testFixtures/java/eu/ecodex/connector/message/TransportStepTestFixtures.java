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

import eu.ecodex.connector.FixtureTimes;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStep;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStepStatus;
import eu.ecodex.connector.link.LinkPartnerTestFixtures;
import java.util.Set;

/**
 * Builds the message transport steps used by the tests.
 */
public final class TransportStepTestFixtures {
    private TransportStepTestFixtures() {
    }

    public static final String TRANSPORT_STEP_ID =
        "1c544c2e-7e60-4647-a4b2-c3c89958b2a7@connector.ecodex.eu";

    public static ConnectorMessageTransportStep createTransportStepWithEvidenceMessage() {
        var statuses = Set.of(
            ConnectorMessageTransportStepStatus.builder()
                .status(ConnectorMessageTransportStatus.SUBMITTED)
                .createdAt(FixtureTimes.NOW)
                .build()
        );
        var message = EvidenceMessageTestFixtures.createSubmissionAcceptanceEvidenceMessage();
        return ConnectorMessageTransportStep
            .builder()
            .identifier(TRANSPORT_STEP_ID)
            .transportedMessageIdentifier(message.identifier())
            .remoteSystemIdentifier(
                message.backendMessageIdentifier()
            )
            .numberOfAttempts(0)
            .status(ConnectorMessageTransportStatus.SUBMITTED)
            .statuses(statuses)
            .linkPartnerName(LinkPartnerTestFixtures.ALICE_BACKEND_NAME)
            .transportedMessage(message)
            .createdAt(FixtureTimes.NOW)
            .updatedAt(FixtureTimes.NOW)
            .build();
    }

    public static ConnectorMessageTransportStep createTransportStepWithBusinessMessage() {
        var statuses = Set.of(
            ConnectorMessageTransportStepStatus.builder()
                .status(ConnectorMessageTransportStatus.SUBMITTED)
                .createdAt(FixtureTimes.NOW)
                .build()
        );
        return ConnectorMessageTransportStep
            .builder()
            .identifier(TRANSPORT_STEP_ID)
            .transportedMessageIdentifier(
                BusinessMessageTestFixtures.createOutboundMessage().identifier()
            )
            .remoteSystemIdentifier(
                BusinessMessageTestFixtures.createOutboundMessage().backendMessageIdentifier()
            )
            .numberOfAttempts(0)
            .status(ConnectorMessageTransportStatus.SUBMITTED)
            .statuses(statuses)
            .linkPartnerName(LinkPartnerTestFixtures.ALICE_BACKEND_NAME)
            .transportedMessage(BusinessMessageTestFixtures.createOutboundMessage())
            .createdAt(FixtureTimes.NOW)
            .updatedAt(FixtureTimes.NOW)
            .build();
    }

    public static ConnectorMessageTransportStep createTransportStepWithBusinessMessage(
        ConnectorMessageTransportStatus status,
        int nbAttempts) {
        var statuses = Set.of(
            ConnectorMessageTransportStepStatus.builder()
                .status(status)
                .createdAt(FixtureTimes.NOW)
                .build()
        );
        return ConnectorMessageTransportStep
            .builder()
            .identifier(TRANSPORT_STEP_ID)
            .transportedMessageIdentifier(
                BusinessMessageTestFixtures.createOutboundMessage().identifier()
            )
            .remoteSystemIdentifier(
                BusinessMessageTestFixtures.createOutboundMessage().backendMessageIdentifier()
            )
            .numberOfAttempts(nbAttempts)
            .status(status)
            .statuses(statuses)
            .linkPartnerName(LinkPartnerTestFixtures.ALICE_BACKEND_NAME)
            .transportedMessage(BusinessMessageTestFixtures.createOutboundMessage())
            .createdAt(FixtureTimes.NOW)
            .updatedAt(FixtureTimes.NOW)
            .build();
    }
}
