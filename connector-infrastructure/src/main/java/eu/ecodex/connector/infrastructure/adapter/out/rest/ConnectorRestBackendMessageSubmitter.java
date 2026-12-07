/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.rest;

import eu.ecodex.connector.application.port.spi.message.ConnectorBackendMessageSubmitter;
import eu.ecodex.connector.application.port.spi.message.ConnectorBackendSubmissionOutcome;
import eu.ecodex.connector.domain.model.link.ConnectorBackendSubmissionMethod;
import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import eu.ecodex.connector.rest.api.dto.ConnectorBackendDeliveryOutcome;
import lombok.NonNull;
import org.springframework.stereotype.Component;

/**
 * Submits messages to the backend through its REST delivery web service.
 */
@Component
public class ConnectorRestBackendMessageSubmitter implements ConnectorBackendMessageSubmitter {
    private final ConnectorBackendDeliveryRestClient backendDeliveryRestClient;

    /**
     * Constructs a new instance.
     *
     * @param backendDeliveryRestClient creates the client of the delivery backend
     */
    public ConnectorRestBackendMessageSubmitter(
        ConnectorBackendDeliveryRestClient backendDeliveryRestClient) {
        this.backendDeliveryRestClient = backendDeliveryRestClient;
    }

    @Override
    public ConnectorBackendSubmissionMethod method() {
        return ConnectorBackendSubmissionMethod.REST;
    }

    @Override
    public ConnectorBackendSubmissionOutcome submit(@NonNull ConnectorMessage message) {
        var acknowledgment = backendDeliveryRestClient.deliverMessage(message);

        return new ConnectorBackendSubmissionOutcome(
            acknowledgment.outcome() == ConnectorBackendDeliveryOutcome.ACCEPTED,
            acknowledgment.backendIdentifier(),
            acknowledgment.resultMessage()
        );
    }
}
