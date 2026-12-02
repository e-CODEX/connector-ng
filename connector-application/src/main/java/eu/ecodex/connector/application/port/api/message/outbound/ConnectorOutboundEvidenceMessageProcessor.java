/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.api.message.outbound;

import eu.ecodex.connector.application.exception.evidence.ConnectorEvidenceException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageNotFoundException;
import eu.ecodex.connector.domain.model.message.ConnectorTriggeredEvidenceMessage;
import jakarta.annotation.Nonnull;

/**
 * Processes backend evidence trigger messages: creates signed REM evidence for a referenced
 * business message and submits the resulting evidence message to the gateway.
 */
public interface ConnectorOutboundEvidenceMessageProcessor {
    /**
     * Processes a backend evidence trigger message by creating signed REM evidence for the
     * referenced business message and submitting the resulting evidence message to the gateway.
     *
     * <p>The method returns normally if the evidence message was created and submitted. If
     * processing fails, the failure is reported by an exception.
     *
     * @param triggeredEvidenceMessage the backend evidence trigger message to process (must not be
     *                                 null)
     *
     * @throws ConnectorEvidenceException        if the trigger has no reference to a business
     *                                           message, or the referenced message is not a
     *                                           gateway-to-backend business message
     * @throws ConnectorMessageNotFoundException if the referenced business message does not exist
     */
    void execute(@Nonnull ConnectorTriggeredEvidenceMessage triggeredEvidenceMessage);
}
