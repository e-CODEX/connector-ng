/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.api.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Result of a backend's processing of a message pushed by the connector.
 *
 * <p>Both values are final answers: the backend has processed the message. Technical failures,
 * such as an invalid request or a temporary outage, are reported with HTTP error statuses instead.
 */
@NotNull
public enum ConnectorBackendDeliveryOutcome {
    /**
     * The backend accepted the message, or had already accepted it earlier.
     */
    ACCEPTED,

    /**
     * The backend refused the message for business reasons.
     */
    REJECTED
}
