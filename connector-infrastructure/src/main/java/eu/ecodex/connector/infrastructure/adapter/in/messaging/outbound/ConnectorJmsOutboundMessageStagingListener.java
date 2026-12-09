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

import eu.ecodex.connector.application.port.api.message.outbound.ConnectorOutboundBusinessMessageStager;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.infrastructure.adapter.in.ConnectorEventHandler;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * JMS listener responsible for handling outbound message staging events.
 *
 * <p>This class implements {@link ConnectorEventHandler} and is triggered
 * asynchronously via a JMS queue when an outbound {@link ConnectorBusinessMessage} enters the
 * staging phase.
 */
@Slf4j
@Component
public class ConnectorJmsOutboundMessageStagingListener
    implements ConnectorEventHandler<ConnectorBusinessMessage> {
    private final ConnectorOutboundBusinessMessageStager outboundBusinessMessageStager;

    public ConnectorJmsOutboundMessageStagingListener(
        ConnectorOutboundBusinessMessageStager outboundBusinessMessageStager) {
        this.outboundBusinessMessageStager = outboundBusinessMessageStager;
    }

    @Override
    @Transactional
    @JmsListener(
        destination = "${connector.queues.outbound-message-staging-queue}",
        concurrency = "${connector.jms.concurrency.outbound-staging:1-5}"
    )
    public void handle(@NonNull ConnectorBusinessMessage message) {
        log.info("Entering outbound message [{}] staging process", message.identifier());
        outboundBusinessMessageStager.execute(message);
    }
}
