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

import eu.ecodex.connector.domain.model.message.ConnectorMessageDirection;
import eu.ecodex.connector.domain.model.message.ConnectorTriggeredEvidenceMessage;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorEvidenceType;
import eu.ecodex.connector.link.LinkPartnerTestFixtures;

/**
 * Builds the triggered evidence messages used by the tests.
 */
public final class TriggeredEvidenceMessageTestFixtures {
    private TriggeredEvidenceMessageTestFixtures() {
    }

    public static ConnectorTriggeredEvidenceMessage createDeliveryTriggeredEvidenceMessage() {
        return ConnectorTriggeredEvidenceMessage
            .builder()
            .identifier("aa86b9d2-59f8-4d20-8051-35d67f0e8fd1@connector.ecodex.eu")
            .backendName(LinkPartnerTestFixtures.ALICE_BACKEND_NAME)
            .direction(ConnectorMessageDirection.BACKEND_TO_GATEWAY)
            .evidenceType(ConnectorEvidenceType.DELIVERY)
            .referenceToIdentifier("a63c5d50-c951-49d3-b5ba-8e54ce69ebbc@connector.ecodex.eu")
            .build();
    }
}
