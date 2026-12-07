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

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.exception.linkpartner.ConnectorLinkPartnerException;
import eu.ecodex.connector.application.exception.message.ConnectorBackendDeliveryException;
import eu.ecodex.connector.application.port.spi.link.ConnectorLinkPartnerProvider;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartner;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartnerName;
import eu.ecodex.connector.message.EvidenceMessageTestFixtures;
import eu.ecodex.connector.rest.api.dto.ConnectorBackendDeliveryOutcome;
import eu.ecodex.connector.rest.api.dto.ConnectorBackendDeliveryResponse;
import java.net.URI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@ExtendWith(MockitoExtension.class)
class ConnectorBackendDeliveryRestClientTest {
    @Mock
    RestClient restClient;
    @Mock
    ConnectorLinkPartnerProvider linkPartnerProvider;
    @InjectMocks
    ConnectorBackendDeliveryRestClient backendDeliveryRestClient;
    @Mock
    private RestClient.RequestBodyUriSpec uriSpec;
    @Mock
    private RestClient.RequestBodySpec bodySpec;
    @Mock
    private RestClient.ResponseSpec responseSpec;

    @Test
    void deliver_message_should_deliver_message_to_the_backend() {
        // Given
        var message = EvidenceMessageTestFixtures
            .createDeliveryEvidenceMessage()
            .toBuilder()
            .backendName("backendName")
            .build();
        var linkPartnerName =
            ConnectorLinkPartnerName.builder().name("default_gateway").build();
        var linkPartner = ConnectorLinkPartner.builder()
            .name(linkPartnerName)
            .pushAddress(URI.create("http://pushEndpoint"))
            .build();

        var expected = ConnectorBackendDeliveryResponse.builder()
            .backendIdentifier("backendIdentifier")
            .outcome(ConnectorBackendDeliveryOutcome.REJECTED)
            .resultMessage("error")
            .build();

        when(restClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(any(URI.class))).thenReturn(bodySpec);
        when(bodySpec.header(any(), any())).thenReturn(bodySpec);
        when(bodySpec.contentType(any())).thenReturn(bodySpec);
        when(bodySpec.body(message)).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(ConnectorBackendDeliveryResponse.class))
            .thenReturn(expected);
        when(linkPartnerProvider.findByName(any())).thenReturn(linkPartner);

        // When
        var response = backendDeliveryRestClient.deliverMessage(message);

        // Then
        assertThat(response).isNotNull().isEqualTo(expected);
        verify(linkPartnerProvider).findByName(linkPartnerName);
        verifyNoMoreInteractions(linkPartnerProvider);
    }

    @Test
    void deliver_message_should_fail_when_backend_cannot_be_reached() {
        // Given
        var message = EvidenceMessageTestFixtures
            .createDeliveryEvidenceMessage()
            .toBuilder()
            .backendName("backendName")
            .build();
        var linkPartnerName =
            ConnectorLinkPartnerName.builder().name("default_gateway").build();
        var linkPartner = ConnectorLinkPartner.builder()
            .name(linkPartnerName)
            .pushAddress(URI.create("http://pushEndpoint"))
            .build();

        when(restClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(any(URI.class))).thenReturn(bodySpec);
        when(bodySpec.header(any(), any())).thenReturn(bodySpec);
        when(bodySpec.contentType(any())).thenReturn(bodySpec);
        when(bodySpec.body(message)).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(ConnectorBackendDeliveryResponse.class))
            .thenThrow(new RestClientException("Cannot reach backend"));
        when(linkPartnerProvider.findByName(any())).thenReturn(linkPartner);

        // When
        assertThrows(
            ConnectorBackendDeliveryException.class,
            () -> backendDeliveryRestClient.deliverMessage(message));

        // Then
        verify(linkPartnerProvider).findByName(linkPartnerName);
        verifyNoMoreInteractions(linkPartnerProvider);
    }


    @Test
    void deliver_message_should_fail_when_partner_not_found() {
        var message = EvidenceMessageTestFixtures
            .createDeliveryEvidenceMessage()
            .toBuilder()
            .backendName("backendName")
            .build();
        when(linkPartnerProvider.findByName(any()))
            .thenThrow(new ConnectorLinkPartnerException("Partner not found"));

        assertThrows(
            ConnectorBackendDeliveryException.class,
            () -> backendDeliveryRestClient.deliverMessage(message));

        var linkPartnerName =
            ConnectorLinkPartnerName.builder().name("default_gateway").build();

        verify(linkPartnerProvider).findByName(linkPartnerName);
        verifyNoInteractions(restClient);
    }
}