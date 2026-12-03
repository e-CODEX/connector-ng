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

import eu.ecodex.connector.application.exception.linkpartner.ConnectorLinkPartnerException;
import eu.ecodex.connector.application.exception.message.ConnectorBackendDeliveryException;
import eu.ecodex.connector.application.port.spi.ConnectorDeliverMessageToBackend;
import eu.ecodex.connector.application.port.spi.link.ConnectorLinkPartnerProvider;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartnerName;
import eu.ecodex.connector.domain.model.message.ConnectorAckMessageDelivery;
import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorApiKeyAuthenticationFilter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/**
 * Implementation of Backend message delivery via REST
 */
@Slf4j
@Component
public class ConnectorBackendDeliveryRestClient implements
    ConnectorDeliverMessageToBackend {
    private static final String DELIVERY_URI = "/api/v1/messages/delivery";
    private final ConnectorLinkPartnerProvider linkPartnerProvider;
    private final RestClient restClient;


    public ConnectorBackendDeliveryRestClient(ConnectorLinkPartnerProvider linkPartnerProvider,
                                              RestClient restClient) {
        this.linkPartnerProvider = linkPartnerProvider;
        this.restClient = restClient;
    }

    @Override
    public ConnectorAckMessageDelivery execute(ConnectorMessage message) {
        try {
            var linkPartnerName = new ConnectorLinkPartnerName(message.linkPartnerName());
            var partner = linkPartnerProvider.findByName(linkPartnerName);
            if (partner == null) {
                throw new ConnectorLinkPartnerException(
                    "Link Partner not found by name %s".formatted(linkPartnerName));
            }
            var partnerApiKeys = linkPartnerProvider.findLinkPartnerApiKeys(linkPartnerName);
            if (partnerApiKeys.isEmpty()) {
                throw new ConnectorLinkPartnerException(
                    "No api key found for Link Partner %s".formatted(linkPartnerName));
            }

            var apiKey = partnerApiKeys.stream().findFirst().get();
            var deliveryEndpoint = partner.pushAddress();

            log.debug("Pushing message {} to {}", message.identifier(), deliveryEndpoint);

            return restClient.post()
                .uri(deliveryEndpoint)
                //.header("Idempotency-Key", message.backendMessageIdentifier())
                .contentType(MediaType.APPLICATION_JSON)
                .header(ConnectorApiKeyAuthenticationFilter.HEADER, apiKey)
                .body(message)
                .retrieve()
                .body(ConnectorAckMessageDelivery.class);

        } catch (ResourceAccessException | ConnectorLinkPartnerException ex) {
            throw new ConnectorBackendDeliveryException("Backend unreachable.", ex.getCause());
        }
    }
}
