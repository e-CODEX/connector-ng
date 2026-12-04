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
 * Indicates that a container received from the gateway could not be processed because of a
 * technical failure, such as a storage outage, and not because the container is invalid.
 *
 * <p>The failure may be transient, so the message must not be rejected: it is retried.
 */
public class ConnectorContainerProcessingException extends RuntimeException {
    public ConnectorContainerProcessingException(String message) {
        super(message);
    }

    public ConnectorContainerProcessingException(String message, Throwable cause) {
        super(message, cause);
    }
}
