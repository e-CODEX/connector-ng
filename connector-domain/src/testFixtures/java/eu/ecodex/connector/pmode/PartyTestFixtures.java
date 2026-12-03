/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.pmode;

import eu.ecodex.connector.domain.model.pmode.ConnectorPartyRoleType;
import eu.ecodex.connector.domain.model.pmode.ConnectorProcessingModeParty;

/**
 * Builds the from and to parties of the fixture processing mode.
 */
public final class PartyTestFixtures {
    public static final String PARTY_ID_TYPE = "urn:oasis:names:tc:ebcore:partyid-type:ecodex";
    public static final String FROM_PARTY_NAME = "service_blue_ecodex";
    public static final String TO_PARTY_NAME = "service_red_ecodex";

    private PartyTestFixtures() {
    }

    public static ConnectorProcessingModeParty createFromParty() {
        return ConnectorProcessingModeParty
            .builder()
            .name(FROM_PARTY_NAME)
            .identifier("BL")
            .identifierType(PARTY_ID_TYPE)
            .role("GW")
            .roleType(ConnectorPartyRoleType.INITIATOR)
            .build();
    }

    public static ConnectorProcessingModeParty createToParty() {
        return ConnectorProcessingModeParty.builder()
                                           .name(TO_PARTY_NAME)
                                           .identifier("RE")
                                           .identifierType(PARTY_ID_TYPE)
                                           .role("GW")
                                           .roleType(ConnectorPartyRoleType.RESPONDER)
                                           .build();
    }
}
