/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.messaging.outbound;

import eu.ecodex.connector.application.port.api.message.outbound.ConnectorOutboundEvidenceMessageProcessor;
import eu.ecodex.connector.domain.model.message.ConnectorTriggeredEvidenceMessage;
import eu.ecodex.connector.infrastructure.adapter.in.ConnectorEventHandler;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * JMS listener that processes backend evidence trigger messages.
 */
@Slf4j
@Component
public class ConnectorJmsOutboundEvidenceTriggerListener
    implements ConnectorEventHandler<ConnectorTriggeredEvidenceMessage> {
    private final ConnectorOutboundEvidenceMessageProcessor outboundEvidenceMessageProcessor;

    public ConnectorJmsOutboundEvidenceTriggerListener(
        ConnectorOutboundEvidenceMessageProcessor outboundEvidenceMessageProcessor) {
        this.outboundEvidenceMessageProcessor = outboundEvidenceMessageProcessor;
    }

    @Override
    @Transactional
    @JmsListener(
        destination = "${connector.queues.outbound-evidence-trigger-queue}",
        concurrency = "${connector.jms.concurrency.outbound-evidence-trigger:1-3}"
    )
    public void handle(@NonNull ConnectorTriggeredEvidenceMessage message) {
        log.info("Processing evidence trigger message [{}]", message.identifier());
        outboundEvidenceMessageProcessor.execute(message);
    }
}
