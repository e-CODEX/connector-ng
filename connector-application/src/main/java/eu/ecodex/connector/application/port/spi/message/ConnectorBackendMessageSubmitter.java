/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.spi.message;

import eu.ecodex.connector.domain.model.link.ConnectorBackendSubmissionMethod;
import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import jakarta.annotation.Nonnull;

/**
 * Port through which the connector submits a message to a backend system. There is one
 * implementation for each {@link ConnectorBackendSubmissionMethod}.
 *
 * <p>An implementation only transports the message: what happens to the message once the backend
 * answered is decided by the caller.
 */
public interface ConnectorBackendMessageSubmitter {
    /**
     * Returns the submission method this submitter implements.
     *
     * @return the submission method
     */
    ConnectorBackendSubmissionMethod method();

    /**
     * Submits the message to the backend of the message.
     *
     * @param message the message to submit
     *
     * @return the answer of the backend
     *
     * @throws RuntimeException if the message could not be handed over to the backend
     */
    ConnectorBackendSubmissionOutcome submit(@Nonnull ConnectorMessage message);
}
