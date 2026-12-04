/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.spi;

import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import eu.ecodex.connector.domain.model.message.ConnectorMessageDeliveryAcknowledgement;

/**
 * Provide a client that deliver a message to the member state backend when connector is configured
 * in push mode.
 *
 * <p>A normal return means the backend acknowledged the message, so the transport step can be
 * marked as delivered. Any failure is reported as failed
 * {@link eu.ecodex.connector.application.exception.message.ConnectorBackendDeliveryException}.
 */
public interface ConnectorPushMessageToBackendProvider {
    /**
     * Pushes the given message to the backend and waits for its acknowledgment.
     *
     * @param message the message to deliver
     */
    ConnectorMessageDeliveryAcknowledgement execute(ConnectorMessage message);
}
