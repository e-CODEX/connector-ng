/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.link;

import eu.ecodex.connector.domain.ConnectorDefaults;
import eu.ecodex.connector.domain.model.link.ConnectorConfigurationSource;
import eu.ecodex.connector.domain.model.link.ConnectorLinkMode;
import eu.ecodex.connector.domain.model.link.ConnectorLinkType;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartner;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartnerName;

/**
 * Builds the link partners used by the tests.
 */
public final class LinkPartnerTestFixtures {
    /**
     * The name of the backend link partner that owns the fixture messages and transport steps.
     */
    public static final String ALICE_BACKEND_NAME = "backend_alice";

    private LinkPartnerTestFixtures() {
    }

    public static ConnectorLinkPartner createDefaultGatewayLinkPartner() {
        var builder = createAbstractLinkPartner();
        builder.type(ConnectorLinkType.GATEWAY);
        builder.name(
            ConnectorLinkPartnerName.builder().name(ConnectorDefaults.DEFAULT_GATEWAY_NAME).build()
        );
        return builder.build();
    }

    public static ConnectorLinkPartner createDefaultBackendLinkPartner() {
        var builder = createAbstractLinkPartner();
        builder.type(ConnectorLinkType.BACKEND);
        builder.name(
            ConnectorLinkPartnerName.builder().name(ConnectorDefaults.DEFAULT_BACKEND_NAME).build()
        );
        return builder.build();
    }

    public static ConnectorLinkPartner createAliceBackendLinkPartner() {
        var builder = createAbstractLinkPartner();
        builder.type(ConnectorLinkType.BACKEND);
        builder.name(ConnectorLinkPartnerName.builder().name(ALICE_BACKEND_NAME).build());
        builder.encryptionAlias("alice");
        builder.certificateDn("cn=alice");
        return builder.build();
    }

    private static ConnectorLinkPartner.ConnectorLinkPartnerBuilder createAbstractLinkPartner() {
        return ConnectorLinkPartner
            .builder()
            .name(
                ConnectorLinkPartnerName.builder()
                                        .name(ConnectorDefaults.DEFAULT_GATEWAY_NAME)
                                        .build()
            )
            .description("linkPartnerDescription")
            .enabled(true)
            .senderMode(ConnectorLinkMode.PUSH)
            .type(ConnectorLinkType.BACKEND)
            .source(ConnectorConfigurationSource.IMPLEMENTATION);
    }
}
