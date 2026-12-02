/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.pmode;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.domain.model.pmode.ConnectorProcessingModeParty;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.jdbc.Sql;

@DisplayName("ConnectorListProcessingModePartiesIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorListProcessingModePartiesIT extends AbstractIntegrationTest {

    @Test
    @Sql({
        "classpath:sql/business-domain.sql",
        "classpath:sql/processing-mode.sql",
        "classpath:sql/processing-mode-party.sql",
    })
    void should_list_connector_pmode_parties() {
        var response = apiClient.get()
                                .uri("/api/v1/processing-modes/default_business_domain/parties")
                                .headers(asBackend())
                                .exchange()
                                .expectStatus().isOk()
                                .returnResult(ConnectorProcessingModeParty[].class);

        var parties = response.getResponseBody();
        assertThat(parties).isNotNull();
        assertThat(parties).hasSize(4);
    }
}
