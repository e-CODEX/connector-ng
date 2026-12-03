/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import eu.ecodex.connector.application.port.api.pmode.ConnectorListProcessingModeActions;
import eu.ecodex.connector.application.port.api.pmode.ConnectorListProcessingModeParties;
import eu.ecodex.connector.application.port.api.pmode.ConnectorListProcessingModeServices;
import eu.ecodex.connector.businessdomain.BusinessDomainIdentifierTestFixtures;
import eu.ecodex.connector.domain.ConnectorDefaults;
import eu.ecodex.connector.domain.model.pmode.ConnectorProcessingModeParty;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.pmode.ConnectorProcessingModeController;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.pmode.ConnectorProcessingModeActionDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.pmode.ConnectorProcessingModeServiceDto;
import eu.ecodex.connector.infrastructure.config.property.c2ctest.Connector2ConnectorTestMessageProperties;
import eu.ecodex.connector.infrastructure.config.property.c2ctest.TestServiceProperties;
import eu.ecodex.connector.pmode.ActionTestFixtures;
import eu.ecodex.connector.pmode.PartyTestFixtures;
import eu.ecodex.connector.pmode.ServiceTestFixtures;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@DisplayName("ConnectorProcessingModeController")
@WebMvcTest(ConnectorProcessingModeController.class)
public class ConnectorProcessingModeControllerTest extends AbstractWebMvcTest {
    private static final String SERVICE_URL = "/api/v1/processing-modes/%s/services";
    private static final String ACTION_URL = "/api/v1/processing-modes/%s/actions";
    private static final String PARTY_URL = "/api/v1/processing-modes/%s/parties";
    private static final String BUSINESS_DOMAIN =
        BusinessDomainIdentifierTestFixtures.DEFAULT_IDENTIFIER;

    @MockitoBean
    private ConnectorListProcessingModeServices listProcessingModeServices;
    @MockitoBean
    private ConnectorListProcessingModeActions listProcessingModeActions;
    @MockitoBean
    private ConnectorListProcessingModeParties listProcessingModeParties;
    @MockitoBean
    Connector2ConnectorTestMessageProperties testMessageProperties;

    @Test
    void should_return_200_with_the_services() {
        when(listProcessingModeServices.execute(any()))
            .thenReturn(List.of(ServiceTestFixtures.createService()));
        when(testMessageProperties.service()).thenReturn(new TestServiceProperties(
            ConnectorDefaults.DEFAULT_TEST_SERVICE_NAME,
            ConnectorDefaults.DEFAULT_TEST_SERVICE_TYPE
        ));

        apiClient.get()
                 .uri(SERVICE_URL.formatted(BUSINESS_DOMAIN))
                 .exchange()
                 .expectStatus().isOk()
                 .expectHeader().contentType(MediaType.APPLICATION_JSON)
                 .expectBody(new ParameterizedTypeReference<List<ConnectorProcessingModeServiceDto>>() { })
                 .value(services -> assertThat(services)
                     .singleElement()
                     .extracting(
                         ConnectorProcessingModeServiceDto::name,
                         ConnectorProcessingModeServiceDto::type
                     )
                     .containsExactly("Connector-TEST", "urn:e-codex:services:"));
    }

    @Test
    void should_return_200_with_the_actions() {
        when(listProcessingModeActions.execute(any()))
            .thenReturn(List.of(ActionTestFixtures.createAction()));
        when(testMessageProperties.action()).thenReturn(ConnectorDefaults.DEFAULT_TEST_ACTION_NAME);

        apiClient.get()
                 .uri(ACTION_URL.formatted(BUSINESS_DOMAIN))
                 .exchange()
                 .expectStatus().isOk()
                 .expectHeader().contentType(MediaType.APPLICATION_JSON)
                 .expectBody(new ParameterizedTypeReference<List<ConnectorProcessingModeActionDto>>() { })
                 .value(actions -> assertThat(actions)
                     .singleElement()
                     .extracting(ConnectorProcessingModeActionDto::name)
                     .isEqualTo("ConTest_Form"));
    }

    @Test
    void should_return_200_with_the_parties() {
        var party = PartyTestFixtures.createToParty();
        when(listProcessingModeParties.execute(any()))
            .thenReturn(List.of(party));

        apiClient.get()
                 .uri(PARTY_URL.formatted(BUSINESS_DOMAIN))
                 .exchange()
                 .expectStatus().isOk()
                 .expectHeader().contentType(MediaType.APPLICATION_JSON)
                 .expectBody(new ParameterizedTypeReference<List<ConnectorProcessingModeParty>>() { })
                 .value(parties -> assertThat(parties)
                     .singleElement()
                     .extracting(
                         ConnectorProcessingModeParty::name,
                         ConnectorProcessingModeParty::identifier,
                         ConnectorProcessingModeParty::identifierType,
                         ConnectorProcessingModeParty::role,
                         ConnectorProcessingModeParty::roleType
                     )
                     .containsExactly(
                         party.name(),
                         party.identifier(),
                         party.identifierType(),
                         party.role(),
                         party.roleType()
                     ));
    }
}
