/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.businessdomain;

import eu.ecodex.connector.domain.model.businessdomain.ConnectorBusinessDomainIdentifier;

/**
 * Builds the identifier of the default business domain.
 */
public final class BusinessDomainIdentifierTestFixtures {
    public static final String DEFAULT_IDENTIFIER = "default_business_domain";

    private BusinessDomainIdentifierTestFixtures() {
    }

    public static ConnectorBusinessDomainIdentifier createDefaultBusinessDomainIdentifier() {
        return ConnectorBusinessDomainIdentifier
                .builder()
                .messageLaneIdentifier(DEFAULT_IDENTIFIER)
                .build();
    }
}
