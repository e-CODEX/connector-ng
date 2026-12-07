/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.soap;

import eu.ecodex.connector.application.port.spi.message.ConnectorBackendMessageSubmitter;
import eu.ecodex.connector.application.port.spi.message.ConnectorBackendSubmissionOutcome;
import eu.ecodex.connector.domain.model.link.ConnectorBackendSubmissionMethod;
import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import eu.ecodex.connector.infrastructure.helper.LegacyMessageHelper;
import lombok.NonNull;
import org.springframework.stereotype.Component;

/**
 * Submits messages to the backend through its SOAP delivery web service.
 */
@Component
public class ConnectorSoapBackendMessageSubmitter implements ConnectorBackendMessageSubmitter {
    private final ConnectorBackendDeliveryServiceClient backendDeliveryServiceClient;
    private final LegacyMessageHelper legacyMessageHelper;

    /**
     * Constructs a new instance.
     *
     * @param backendDeliveryServiceClient creates the client of the delivery web service of a
     *                                     backend
     * @param legacyMessageHelper          converts a message to the model of the web service
     */
    public ConnectorSoapBackendMessageSubmitter(
        ConnectorBackendDeliveryServiceClient backendDeliveryServiceClient,
        LegacyMessageHelper legacyMessageHelper) {
        this.backendDeliveryServiceClient = backendDeliveryServiceClient;
        this.legacyMessageHelper = legacyMessageHelper;
    }

    @Override
    public ConnectorBackendSubmissionMethod method() {
        return ConnectorBackendSubmissionMethod.SOAP;
    }

    @Override
    public ConnectorBackendSubmissionOutcome submit(@NonNull ConnectorMessage message) {
        var deliveryWebService = backendDeliveryServiceClient.createClient(message.backendName());
        var backendMessage = legacyMessageHelper.convertMessage(message);
        var acknowledgment = deliveryWebService.deliverMessage(backendMessage);

        return new ConnectorBackendSubmissionOutcome(
            acknowledgment.isResult(),
            acknowledgment.getMessageId(),
            acknowledgment.getResultMessage()
        );
    }
}
