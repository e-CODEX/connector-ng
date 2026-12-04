/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.exception.container;

/**
 * Indicates that a container received from the gateway is invalid: it is malformed, it breaks
 * the extraction limits, or it does not pass the security checks.
 *
 * <p>The failure is permanent, so the message is rejected and retrying it is pointless.
 */
public class ConnectorInvalidContainerException extends RuntimeException {
    public ConnectorInvalidContainerException(String message) {
        super(message);
    }

    public ConnectorInvalidContainerException(String message, Throwable cause) {
        super(message, cause);
    }
}
