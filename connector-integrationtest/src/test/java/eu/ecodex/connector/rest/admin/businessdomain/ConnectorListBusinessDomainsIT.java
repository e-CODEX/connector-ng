/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.admin.businessdomain;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.fixture.WithBusinessDomain;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.ConnectorBusinessDomainDto;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;

@DisplayName("ConnectorListBusinessDomainsIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorListBusinessDomainsIT extends AbstractIntegrationTest {
    @Test
    @WithBusinessDomain
    @WithUsers
    void should_list_connector_business_domains() {
        apiClient.get()
            .uri("/api/v1/admin/business-domains")
            .headers(asAdmin())
            .exchange()
            .expectStatus().isOk()
            .expectBody(new ParameterizedTypeReference<List<ConnectorBusinessDomainDto>>() {
            })
            .value(businessDomains -> {
                assertThat(businessDomains).isNotNull();
                assert businessDomains != null;
                assertThat(businessDomains.size()).isEqualTo(1);
            });
    }
}
