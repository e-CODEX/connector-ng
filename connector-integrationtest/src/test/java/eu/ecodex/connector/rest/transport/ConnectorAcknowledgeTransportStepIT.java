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

import static org.assertj.core.api.Assertions.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.RestTestClient;

@DisplayName("ConnectorAcknowledgeTransportStepIT REST")
@Sql(
    statements = "DELETE FROM connector_business_domains WHERE id > 0",
    executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS
)
public class ConnectorAcknowledgeTransportStepIT extends AbstractIntegrationTest {
    private static final String URL = "/api/v1/transport-steps/{identifier}/acknowledge";
    private static final String PENDING_URL = "/api/v1/transport-steps/pending";
    private static final String PENDING_STEP =
        "b0f19c4c-ac3e-438c-9951-8e3a5211fed4@connector.ecodex.eu_backend_alice";
    private static final String PULLED_STEP =
        "6676c97f-7463-43af-a800-ee560e1c3ed0@connector.ecodex.eu_backend_alice";
    private static final String STEP_OF_ANOTHER_BACKEND =
        "6ddf5305-fc2f-4412-8b8e-e6862a4e87c0@connector.ecodex.eu_backend_other";
    private static final String SUCCESS = """
        {"status": "SUCCESS", "assignedBackendMessageIdentifier": "backend-1"}
        """;
    private static final String FAILURE = """
        {"status": "FAILURE", "errors": [
          {"label": "REJECTED", "details": "unknown party", "source": "backend"}
        ]}
        """;

    @Autowired
    private RestTestClient apiClient;

    @AfterEach
    void cleanUp() {
        cleanDb();
    }

    private RestTestClient.ResponseSpec acknowledge(String identifier, String body) {
        return apiClient.post()
                        .uri(URL, identifier)
                        .header(API_KEY_HEADER, API_KEY)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .exchange();
    }

    private String statusOf(String stepIdentifier) {
        return jdbcTemplate.queryForObject(
            "SELECT status FROM connector_message_transport_steps WHERE identifier = ?",
            String.class,
            stepIdentifier
        );
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @Sql({
        "classpath:sql/business-domain.sql",
        "classpath:sql/processing-mode.sql",
        "classpath:sql/processing-mode-party.sql",
        "classpath:sql/processing-mode-service.sql",
        "classpath:sql/processing-mode-action.sql",
        "classpath:sql/message.sql",
        "classpath:sql/message-as4-properties.sql",
        "classpath:sql/attachment.sql",
        "classpath:sql/message-business-content.sql",
        "classpath:sql/message-business-document.sql",
        "classpath:sql/message-transport-step.sql",
        "classpath:sql/message-transport-step-statuses.sql"
    })
    private @interface WithReferenceData {
    }

    @Nested
    @DisplayName("when the backend answers")
    class WhenTheBackendAnswers {
        @Test
        @WithReferenceData
        void should_mark_the_step_as_delivered_and_no_longer_list_it_as_pending() {
            acknowledge(PENDING_STEP, SUCCESS).expectStatus().isNoContent();

            assertThat(statusOf(PENDING_STEP)).isEqualTo("DELIVERED");
            apiClient.get()
                     .uri(PENDING_URL)
                     .header(API_KEY_HEADER, API_KEY)
                     .exchange()
                     .expectStatus().isOk()
                     .expectBody(String[].class)
                     .value(identifiers -> assertThat(identifiers).isEmpty());
        }

        @Test
        @WithReferenceData
        void should_mark_the_message_as_delivered_with_the_identifier_of_the_backend() {
            acknowledge(PENDING_STEP, SUCCESS).expectStatus().isNoContent();

            var message = jdbcTemplate.queryForMap(
                "SELECT status, backend_message_identifier, delivered_to_link_partner_at "
                    + "FROM connector_messages WHERE identifier = ?",
                "7a169fa8-1f0d-4a2c-aade-796b0b02fe58@connector.ecodex.eu"
            );
            assertThat(message).containsEntry("backend_message_identifier", "backend-1");
            assertThat(message.get("delivered_to_link_partner_at")).isNotNull();
        }

        @Test
        @WithReferenceData
        void should_mark_a_pulled_step_as_delivered() {
            acknowledge(PULLED_STEP, SUCCESS).expectStatus().isNoContent();

            assertThat(statusOf(PULLED_STEP)).isEqualTo("DELIVERED");
        }

        @Test
        @WithReferenceData
        void should_mark_the_step_as_failed_and_keep_the_errors_of_the_backend() {
            acknowledge(PENDING_STEP, FAILURE).expectStatus().isNoContent();

            assertThat(statusOf(PENDING_STEP)).isEqualTo("FAILED");
            var errors = jdbcTemplate.queryForList(
                "SELECT label, details, source FROM connector_message_errors "
                    + "WHERE message_id IN (SELECT id FROM connector_messages "
                    + "WHERE identifier = ?)",
                "7a169fa8-1f0d-4a2c-aade-796b0b02fe58@connector.ecodex.eu"
            );
            assertThat(errors).singleElement().satisfies(error -> {
                assertThat(error).containsEntry("label", "REJECTED");
                assertThat(error).containsEntry("details", "unknown party");
                assertThat(error).containsEntry("source", "backend");
            });
        }

        @Test
        @WithReferenceData
        void should_ignore_an_answer_repeated_after_the_delivery() {
            acknowledge(PENDING_STEP, SUCCESS).expectStatus().isNoContent();
            acknowledge(PENDING_STEP, FAILURE).expectStatus().isNoContent();

            assertThat(statusOf(PENDING_STEP)).isEqualTo("DELIVERED");
        }
    }

    @Nested
    @DisplayName("when the answer is refused")
    class WhenTheAnswerIsRefused {
        @Test
        @WithReferenceData
        void should_answer_404_for_an_unknown_step() {
            acknowledge("unknown-step", SUCCESS).expectStatus().isNotFound();
        }

        @Test
        @WithReferenceData
        void should_answer_404_for_the_step_of_another_backend_and_leave_it_alone() {
            acknowledge(STEP_OF_ANOTHER_BACKEND, SUCCESS).expectStatus().isNotFound();

            assertThat(statusOf(STEP_OF_ANOTHER_BACKEND)).isEqualTo("READY_FOR_PULL");
        }

        @Test
        @WithReferenceData
        void should_answer_400_for_a_success_without_the_identifier_of_the_backend() {
            acknowledge(PENDING_STEP, "{\"status\": \"SUCCESS\"}")
                .expectStatus().isBadRequest();

            assertThat(statusOf(PENDING_STEP)).isEqualTo("READY_FOR_PULL");
        }

        @Test
        @WithReferenceData
        void should_answer_400_for_a_failure_without_errors() {
            acknowledge(PENDING_STEP, "{\"status\": \"FAILURE\"}")
                .expectStatus().isBadRequest();

            assertThat(statusOf(PENDING_STEP)).isEqualTo("READY_FOR_PULL");
        }

        @Test
        @WithReferenceData
        void should_answer_400_for_an_error_without_label_details_or_source() {
            acknowledge(PENDING_STEP, "{\"status\": \"FAILURE\", \"errors\": [{}]}")
                .expectStatus().isBadRequest();
            acknowledge(PENDING_STEP, "{\"status\": \"FAILURE\", \"errors\": [null]}")
                .expectStatus().isBadRequest();

            assertThat(statusOf(PENDING_STEP)).isEqualTo("READY_FOR_PULL");
        }

        @Test
        @WithReferenceData
        void should_answer_400_for_an_unknown_status() {
            acknowledge(PENDING_STEP, "{\"status\": \"MAYBE\"}")
                .expectStatus().isBadRequest();
        }
    }

    @Nested
    @DisplayName("when the request is not from a backend")
    class WhenTheRequestIsNotFromABackend {
        @Test
        @WithReferenceData
        void should_answer_401_without_api_key() {
            apiClient.post()
                     .uri(URL, PENDING_STEP)
                     .contentType(MediaType.APPLICATION_JSON)
                     .body(SUCCESS)
                     .exchange()
                     .expectStatus().isUnauthorized();

            assertThat(statusOf(PENDING_STEP)).isEqualTo("READY_FOR_PULL");
        }

        @Test
        @WithReferenceData
        void should_answer_401_with_an_unknown_api_key() {
            apiClient.post()
                     .uri(URL, PENDING_STEP)
                     .header(API_KEY_HEADER, "not-the-key")
                     .contentType(MediaType.APPLICATION_JSON)
                     .body(SUCCESS)
                     .exchange()
                     .expectStatus().isUnauthorized();

            assertThat(statusOf(PENDING_STEP)).isEqualTo("READY_FOR_PULL");
        }

        @Test
        @WithReferenceData
        @Sql({"classpath:sql/user.sql"})
        void should_not_let_an_administrator_acknowledge_a_step() {
            apiClient.post()
                     .uri(URL, PENDING_STEP)
                     .header(HttpHeaders.AUTHORIZATION, "Bearer " + generateDefaultAdminToken())
                     .contentType(MediaType.APPLICATION_JSON)
                     .body(SUCCESS)
                     .exchange()
                     .expectStatus().is4xxClientError();

            assertThat(statusOf(PENDING_STEP)).isEqualTo("READY_FOR_PULL");
        }
    }
}
