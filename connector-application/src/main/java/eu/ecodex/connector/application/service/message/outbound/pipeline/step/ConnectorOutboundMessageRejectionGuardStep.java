/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.message.outbound.pipeline.step;

import eu.ecodex.connector.application.exception.linkpartner.ConnectorGatewaySubmissionException;
import eu.ecodex.connector.application.port.api.message.pipeline.ConnectorMessageStep;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageRepository;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Refuses an outbound message whose rejection evidence has already been sent.
 *
 * <p>A message which failed is rejected, then dead-lettered. Processing it again, through a
 * redelivery or a replay from the dead letter queue, could send an acceptance to the backend
 * after the rejection, so the message is refused instead.
 */
@Slf4j
@Component
public class ConnectorOutboundMessageRejectionGuardStep
    implements ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage> {
    private final ConnectorMessageRepository messageRepository;

    /**
     * Creates the step.
     *
     * @param messageRepository the repository telling whether a message was already rejected
     */
    public ConnectorOutboundMessageRejectionGuardStep(
        ConnectorMessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }

    @Override
    public ConnectorBusinessMessage execute(@NonNull ConnectorBusinessMessage outboundMessage) {
        var current = this.messageRepository.findByIdentifier(outboundMessage.identifier());
        if (current != null && current.isRejected()) {
            log.warn(
                "Message [{}] was already rejected: it is not processed again",
                outboundMessage.identifier()
            );
            throw new ConnectorGatewaySubmissionException(
                "Message was already rejected and is not processed again", null
            );
        }

        return outboundMessage;
    }
}
