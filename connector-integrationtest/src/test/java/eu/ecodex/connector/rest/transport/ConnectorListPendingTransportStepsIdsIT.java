/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.transport;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.WithTransportSteps;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ConnectorListPendingTransportStepsIdsIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorListPendingTransportStepsIdsIT extends AbstractIntegrationTest {
    private static final String URL = "/api/v1/transport-steps/pending";

    @Test
    @WithTransportSteps
    void should_list_only_the_ready_for_pull_steps_of_the_backend_of_the_api_key() {
        apiClient.get()
                 .uri(URL)
                 .headers(asBackend())
                 .exchange()
                 .expectStatus().isOk()
                 .expectBody(String[].class)
                 .value(identifiers -> assertThat(identifiers).containsExactly(
                     "b0f19c4c-ac3e-438c-9951-8e3a5211fed4@connector.ecodex.eu_backend_alice"
                 ));
    }

    @Test
    void should_list_nothing_when_the_backend_has_no_pending_step() {
        apiClient.get()
                 .uri(URL)
                 .headers(asBackend())
                 .exchange()
                 .expectStatus().isOk()
                 .expectBody(String[].class)
                 .value(identifiers -> assertThat(identifiers).isEmpty());
    }

    @Test
    void should_answer_401_without_api_key() {
        apiClient.get().uri(URL).exchange().expectStatus().isUnauthorized();
    }

    @Test
    void should_answer_401_with_an_unknown_api_key() {
        apiClient.get()
                 .uri(URL)
                 .headers(asBackend("not-the-key"))
                 .exchange()
                 .expectStatus().isUnauthorized();
    }

    @Test
    @WithUsers
    void should_not_list_the_pending_steps_to_an_administrator() {
        apiClient.get()
                 .uri(URL)
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().is4xxClientError();
    }
}
