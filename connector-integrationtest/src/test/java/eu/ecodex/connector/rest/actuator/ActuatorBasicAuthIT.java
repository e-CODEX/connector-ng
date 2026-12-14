/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.actuator;

import eu.ecodex.connector.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Actuator basic authentication REST")
public class ActuatorBasicAuthIT extends AbstractIntegrationTest {
    private static final String HEALTH = "/actuator/health";
    private static final String LIVENESS = "/actuator/health/liveness";
    private static final String READINESS = "/actuator/health/readiness";

    @Test
    void should_reject_actuator_health_without_credentials() {
        apiClient.get()
                 .uri(HEALTH)
                 .exchange()
                 .expectStatus()
                 .isUnauthorized();
    }

    @Test
    void should_reject_actuator_health_with_wrong_credentials() {
        apiClient.get()
                 .uri(HEALTH)
                 .headers(headers -> headers.setBasicAuth("swagger", "wrong"))
                 .exchange()
                 .expectStatus()
                 .isUnauthorized();
    }

    @Test
    void should_serve_actuator_health_with_valid_credentials() {
        apiClient.get()
                 .uri(HEALTH)
                 .headers(headers -> headers.setBasicAuth("swagger", "swagger"))
                 .exchange()
                 .expectStatus()
                 .isOk();
    }

    @Test
    void should_not_accept_jwt_on_actuator_health() {
        apiClient.get()
                 .uri(HEALTH)
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus()
                 .isUnauthorized();
    }

    @Test
    void should_serve_the_liveness_probe_without_credentials_and_without_details() {
        apiClient.get()
                 .uri(LIVENESS)
                 .exchange()
                 .expectStatus()
                 .isOk()
                 .expectBody()
                 .jsonPath("$.status").isEqualTo("UP")
                 .jsonPath("$.components").doesNotExist();
    }

    @Test
    void should_serve_the_readiness_probe_without_credentials_and_without_details() {
        apiClient.get()
                 .uri(READINESS)
                 .exchange()
                 .expectStatus()
                 .isOk()
                 .expectBody()
                 .jsonPath("$.status").isEqualTo("UP")
                 .jsonPath("$.components").doesNotExist();
    }

    @Test
    void should_report_the_storage_and_the_database_pool_with_valid_credentials() {
        apiClient.get()
                 .uri(HEALTH)
                 .headers(headers -> headers.setBasicAuth("swagger", "swagger"))
                 .exchange()
                 .expectStatus()
                 .isOk()
                 .expectBody()
                 .jsonPath("$.components.storage.status").isEqualTo("UP")
                 .jsonPath("$.components.databasePool.status").isEqualTo("UP");
    }
}
