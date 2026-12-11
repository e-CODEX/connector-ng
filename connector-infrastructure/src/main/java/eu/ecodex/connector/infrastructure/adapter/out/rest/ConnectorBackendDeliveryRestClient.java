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
import eu.ecodex.connector.application.port.spi.link.ConnectorLinkPartnerProvider;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartnerName;
import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorApiKeyAuthenticationFilter;
import eu.ecodex.connector.rest.api.dto.ConnectorBackendDeliveryResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Implementation of Backend message delivery via REST.
 *
 * <p>Pushes a message to the backend of its link partner over REST.
 */
@Slf4j
@Component
public class ConnectorBackendDeliveryRestClient {
    private final ConnectorLinkPartnerProvider linkPartnerProvider;
    private final RestClient restClient;

    public ConnectorBackendDeliveryRestClient(ConnectorLinkPartnerProvider linkPartnerProvider,
                                              RestClient restClient) {
        this.linkPartnerProvider = linkPartnerProvider;
        this.restClient = restClient;
    }

    /**
     * Submit message to the linked partner in the message.
     *
     * @param message the message to submit
     *
     * @return Backend delivery acknowledgment
     */
    public ConnectorBackendDeliveryResponse deliverMessage(ConnectorMessage message) {
        try {
            var linkPartnerName = new ConnectorLinkPartnerName(message.linkPartnerName());
            var partner = linkPartnerProvider.findByName(linkPartnerName);
            if (partner == null) {
                throw new ConnectorLinkPartnerException(
                    "Link Partner not found by name %s".formatted(linkPartnerName));
            }
            var deliveryEndpoint = partner.pushAddress();
            log.debug("Pushing message {} to {}", message.identifier(), deliveryEndpoint);

            return restClient.post()
                .uri(deliveryEndpoint)
                .contentType(MediaType.APPLICATION_JSON)
                //TODO determine which api-key to use.
                .header(ConnectorApiKeyAuthenticationFilter.HEADER, "apiKey")
                .body(message)
                .retrieve()
                .body(ConnectorBackendDeliveryResponse.class);
        } catch (ConnectorLinkPartnerException ex) {
            throw new ConnectorBackendDeliveryException("Partner backend configuration error", ex);
        } catch (RestClientException ex) {
            throw new ConnectorBackendDeliveryException("Could not deliver message to backend", ex);
        } catch (Exception ex) {
            throw new ConnectorBackendDeliveryException(
                "Unexpected error while delivering message to backend '%s'"
                    .formatted(message.linkPartnerName()), ex);
        }
    }
}
