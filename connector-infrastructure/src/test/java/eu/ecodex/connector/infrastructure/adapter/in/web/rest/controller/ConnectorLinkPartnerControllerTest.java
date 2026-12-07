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

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import eu.ecodex.connector.application.port.api.link.ConnectorListLinkPartners;
import eu.ecodex.connector.domain.model.link.ConnectorBackendSubmissionMethod;
import eu.ecodex.connector.domain.model.link.ConnectorLinkType;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice.ErrorResponse;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.linkpartner.ConnectorLinkPartnerController;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.ConnectorLinkPartnerDto;
import eu.ecodex.connector.link.LinkPartnerTestFixtures;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@DisplayName("ConnectorLinkPartnerController")
@WebMvcTest(ConnectorLinkPartnerController.class)
public class ConnectorLinkPartnerControllerTest extends AbstractWebMvcTest {
    private static final String URL = "/api/v1/link-partners";

    @MockitoBean
    private ConnectorListLinkPartners listLinkPartners;

    @Test
    void should_return_200_with_all_the_link_partners() {
        when(listLinkPartners.execute(any()))
            .thenReturn(List.of(
                LinkPartnerTestFixtures
                    .createAliceBackendLinkPartner()
                    .toBuilder()
                    .submissionMethod(ConnectorBackendSubmissionMethod.REST)
                    .build()
            ));

        apiClient.get()
                 .uri(URL)
                 .exchange()
                 .expectStatus().isOk()
                 .expectHeader().contentType(MediaType.APPLICATION_JSON)
                 .expectBody(new ParameterizedTypeReference<List<ConnectorLinkPartnerDto>>() { })
                 .value(linkPartners -> {
                     assertThat(linkPartners).hasSize(1);
                     assertThat(linkPartners.getFirst().submissionMethod())
                         .isEqualTo(ConnectorBackendSubmissionMethod.REST);
                 });

        verify(listLinkPartners).execute(null);
    }

    @Test
    void should_return_an_empty_list_when_no_link_partner_matches_the_type() {
        when(listLinkPartners.execute(any()))
            .thenReturn(List.of());

        apiClient.get()
                 .uri(uri -> uri.path(URL).queryParam("linkType", "BACKEND").build())
                 .exchange()
                 .expectStatus().isOk()
                 .expectHeader().contentType(MediaType.APPLICATION_JSON)
                 .expectBody(new ParameterizedTypeReference<List<ConnectorLinkPartnerDto>>() { })
                 .value(linkPartners -> assertThat(linkPartners).isEmpty());

        verify(listLinkPartners).execute(ConnectorLinkType.BACKEND);
    }

    @Test
    void should_return_400_when_invalid_link_partner_type() {
        apiClient.get()
                 .uri(uri -> uri.path(URL).queryParam("linkType", "INVALID").build())
                 .exchange()
                 .expectStatus().isBadRequest()
                 .expectHeader().contentType(MediaType.APPLICATION_JSON)
                 .expectBody(ErrorResponse.class)
                 .value(error -> assertThat(error).isEqualTo(new ErrorResponse(
                     HttpStatus.BAD_REQUEST.value(),
                     "linkType must be one of: [BACKEND, GATEWAY]"
                 )));
    }
}
