/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.link;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.domain.model.link.ConnectorLinkType;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.ConnectorLinkPartnerDto;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ConnectorListLinkPartnersIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorListLinkPartnersIT extends AbstractIntegrationTest {
    private static final String URL = "/api/v1/link-partners";

    @Test
    void should_list_the_connector_link_partners() {
        var response = apiClient.get()
                                .uri(URL)
                                .headers(asBackend())
                                .exchange()
                                .expectStatus().isOk()
                                .returnResult(ConnectorLinkPartnerDto[].class);

        var linkPartners = response.getResponseBody();
        assertThat(linkPartners).isNotNull();
        assertThat(linkPartners).hasSize(3);
    }

    @Test
    void should_list_connector_link_partners_matching_filter() {
        var response = apiClient.get()
                                .uri(URL.concat("?linkType=BACKEND"))
                                .headers(asBackend())
                                .exchange()
                                .expectStatus().isOk()
                                .returnResult(ConnectorLinkPartnerDto[].class);

        var linkPartners = response.getResponseBody();
        assertThat(linkPartners)
            .isNotNull()
            .hasSize(2)
            .allSatisfy(partner -> assertThat(partner.type()).isEqualTo(ConnectorLinkType.BACKEND))
            .extracting(ConnectorLinkPartnerDto::testOnly)
            .contains(true);
    }
}
