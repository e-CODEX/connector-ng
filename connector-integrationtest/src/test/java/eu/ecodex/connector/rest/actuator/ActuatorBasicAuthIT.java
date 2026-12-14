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

import static org.assertj.core.api.Assertions.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Actuator basic authentication REST")
public class ActuatorBasicAuthIT extends AbstractIntegrationTest {
    private static final String HEALTH = "/actuator/health";
    private static final String LIVENESS = "/actuator/health/liveness";
    private static final String READINESS = "/actuator/health/readiness";
    private static final String METRICS = "/actuator/metrics";
    private static final String PROMETHEUS = "/actuator/prometheus";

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

    @ParameterizedTest
    @ValueSource(strings = {LIVENESS, READINESS})
    void should_reject_the_probes_without_credentials(String probe) {
        apiClient.get()
                 .uri(probe)
                 .exchange()
                 .expectStatus()
                 .isUnauthorized();
    }

    @ParameterizedTest
    @ValueSource(strings = {LIVENESS, READINESS})
    void should_reject_the_probes_with_wrong_credentials(String probe) {
        apiClient.get()
                 .uri(probe)
                 .headers(headers -> headers.setBasicAuth("swagger", "wrong"))
                 .exchange()
                 .expectStatus()
                 .isUnauthorized();
    }

    @ParameterizedTest
    @ValueSource(strings = {LIVENESS, READINESS})
    void should_serve_the_probes_without_details_with_valid_credentials(String probe) {
        apiClient.get()
                 .uri(probe)
                 .headers(headers -> headers.setBasicAuth("swagger", "swagger"))
                 .exchange()
                 .expectStatus()
                 .isOk()
                 .expectBody()
                 .jsonPath("$.status").isEqualTo("UP")
                 .jsonPath("$.components").doesNotExist();
    }

    @ParameterizedTest
    @ValueSource(strings = {LIVENESS, READINESS})
    void should_not_accept_jwt_on_the_probes(String probe) {
        apiClient.get()
                 .uri(probe)
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus()
                 .isUnauthorized();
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

    @Test
    void should_reject_the_metrics_without_credentials() {
        apiClient.get()
                 .uri(METRICS)
                 .exchange()
                 .expectStatus()
                 .isUnauthorized();

        apiClient.get()
                 .uri(PROMETHEUS)
                 .exchange()
                 .expectStatus()
                 .isUnauthorized();
    }

    @Test
    void should_list_the_metrics_with_valid_credentials() {
        apiClient.get()
                 .uri(METRICS)
                 .headers(headers -> headers.setBasicAuth("swagger", "swagger"))
                 .exchange()
                 .expectStatus()
                 .isOk()
                 .expectBody()
                 .jsonPath("$.names[?(@ == 'jvm.memory.used')]").exists();
    }

    @Test
    void should_tag_the_metrics_with_the_application() {
        apiClient.get()
                 .uri(METRICS + "/jvm.memory.used")
                 .headers(headers -> headers.setBasicAuth("swagger", "swagger"))
                 .exchange()
                 .expectStatus()
                 .isOk()
                 .expectBody()
                 .jsonPath("$.availableTags[?(@.tag == 'application')].values[0]")
                 .isEqualTo("connector");
    }

    @Test
    void should_serve_the_metrics_in_the_prometheus_format_with_the_application_tag() {
        apiClient.get()
                 .uri(PROMETHEUS)
                 .headers(headers -> headers.setBasicAuth("swagger", "swagger"))
                 .exchange()
                 .expectStatus()
                 .isOk()
                 .expectBody(String.class)
                 .value(body -> assertThat(body)
                     .contains("jvm_memory_used_bytes")
                     .contains("application=\"connector\""));
    }
}
