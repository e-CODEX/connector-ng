/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.admin.message;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.WithMessageData;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.application.port.query.stats.ConnectorMessageStats;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;

@DisplayName("ConnectorRetrieveMessageStatsIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorRetrieveMessageStatsIT extends AbstractIntegrationTest {

    @Test
    @WithMessageData
    @WithUsers
    void should_retrieve_statistics_for_connector_messages() {
        apiClient.get()
            .uri("/api/v1/admin/messages/stats")
            .headers(asAdmin())
            .exchange()
            .expectStatus().isOk()
            .expectBody(new ParameterizedTypeReference<ConnectorMessageStats>() {
            })
            .value(stats -> {
                assertThat(stats).isNotNull();
                assert stats != null;
                assertThat(stats.all()).isNotNull();
                assertThat(stats.all().total()).isEqualTo(4);
                assertThat(stats.all().delivered()).isZero();
                assertThat(stats.all().rejected()).isZero();
                assertThat(stats.all().pending()).isEqualTo(4);

                assertThat(stats.outbound()).isNotNull();
                assertThat(stats.outbound().total()).isEqualTo(1);
                assertThat(stats.outbound().delivered()).isZero();
                assertThat(stats.outbound().rejected()).isZero();
                assertThat(stats.outbound().pending()).isEqualTo(1);

                assertThat(stats.inbound()).isNotNull();
                assertThat(stats.inbound().total()).isEqualTo(3);
                assertThat(stats.inbound().delivered()).isZero();
                assertThat(stats.inbound().rejected()).isZero();
                assertThat(stats.inbound().pending()).isEqualTo(3);
            });
    }
}
