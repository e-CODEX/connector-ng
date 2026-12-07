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

import static eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus.FAILED;
import static eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus.READY_FOR_PULL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import eu.ecodex.connector.AbstractBackendPullIntegrationTest;
import eu.ecodex.connector.WithTransportSteps;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.application.port.query.auth.ConnectorUserAuthenticationResult;
import eu.ecodex.connector.application.port.spi.auth.user.ConnectorUserRepository;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageTransportStepRepository;
import eu.ecodex.connector.domain.model.user.ConnectorRoleName;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.login.ConnectorLoginRequest;
import jakarta.jms.MapMessage;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.EntityExchangeResult;
import org.springframework.test.web.servlet.client.RestTestClient;

@DisplayName("ConnectorRetryTransportStepsIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorRetryTransportStepsIT extends AbstractBackendPullIntegrationTest {
    @Autowired
    private ConnectorUserRepository userRepository;
    @Autowired
    private ConnectorMessageTransportStepRepository transportStepRepository;

    @Test
    @WithUsers
    void should_failed_when_unauthorized_user_retry_transport_step() {
        var username = "test-user-it";
        var loginRequest = ConnectorLoginRequest.builder()
                                                .username(username)
                                                .password("password")
                                                .build();

        var existing = userRepository.findByUsername(username);
        assertThat(existing).isNotEmpty();
        assertThat(existing.get().roleNames()).doesNotContain(ConnectorRoleName.ADMIN.name());

        var loginResponse = apiClient.post()
                                     .uri("/api/v1/auth/login")
                                     .contentType(MediaType.APPLICATION_JSON)
                                     .body(loginRequest)
                                     .exchange()
                                     .expectStatus()
                                     .isOk()
                                     .returnResult(ConnectorUserAuthenticationResult.class);

        assertThat(loginResponse).isNotNull();
        assertThat(loginResponse.getResponseBody()).isNotNull();
        var accessToken = loginResponse.getResponseBody().accessToken();

        var transportIdentifier =
            "b0f19c4c-ac3e-438c-9951-8e3a5211fed4@connector.ecodex.eu_backend_alice";
        apiClient.post()
                 .uri(buildUrl(transportIdentifier))
                 .headers(asBearer(accessToken))
                 .exchange()
                 .expectStatus()
                 .isForbidden();
    }

    @Test
    @WithTransportSteps
    @WithUsers
    void should_retry_transport_step_when_is_retriable() {
        // Given
        var transportIdentifier =
            "b0f19c4c-ac3e-438c-9951-8e3a5211fed4@connector.ecodex.eu_backend_alice";
        var transportStep = transportStepRepository.findByIdentifier(transportIdentifier);
        assertThat(transportStep).isNotNull();
        assertThat(transportStep.status()).isEqualTo(READY_FOR_PULL);
        assertThat(transportStep.numberOfAttempts()).isOne();

        apiClient.post()
                 .uri(buildUrl(transportIdentifier))
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus()
                 .isOk();
    }

    @Test
    @WithTransportSteps
    @WithUsers
    void should_not_retry_transport_step_when_is_not_retriable() {
        var transportIdentifier =
            "8af8af19-839a-4594-a19d-40d67868474c@connector.ecodex.eu_backend_alice";
        apiClient.post()
                 .uri(buildUrl(transportIdentifier))
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().isEqualTo(409);
    }

    @Test
    @WithTransportSteps
    @WithUsers
    void should_retry_a_transport_step_only_once_when_retried_concurrently() throws Exception {
        // Given: a failed step for a message going to the gateway, whose status the submission
        // changes within the retry itself
        var transportIdentifier =
            "8af8af19-839a-4594-a19d-40d67868474c@connector.ecodex.eu_backend_alice";
        jdbcTemplate.update(
            "UPDATE connector_message_transport_steps SET status = 'FAILED', "
                + "transported_message = REPLACE(transported_message, "
                + "'GATEWAY_TO_BACKEND', 'BACKEND_TO_GATEWAY') WHERE identifier = ?",
            transportIdentifier
        );
        jdbcTemplate.queryForList("SELECT identifier FROM connector_message_attachments", String.class)
                    .forEach(key -> storeAttachment(key, new byte[] {1, 2, 3}));
        var token = generateDefaultAdminToken();
        var callers = 4;
        var start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(callers);

        // When
        List<Future<EntityExchangeResult<String>>> responses = new ArrayList<>();
        try {
            for (int i = 0; i < callers; i++) {
                responses.add(executor.submit(() -> {
                    start.await();
                    return apiClient.post()
                                    .uri(buildUrl(transportIdentifier))
                                    .headers(asBearer(token))
                                    .exchange()
                                    .returnResult(String.class);
                }));
            }
            start.countDown();

            var results = new ArrayList<EntityExchangeResult<String>>();
            for (var response : responses) {
                results.add(response.get(60, TimeUnit.SECONDS));
            }

            // Then: one retry went through, the others were refused because the step had been
            // retried, not because something broke while retrying it
            assertThat(results)
                .extracting(result -> result.getStatus().value())
                .containsExactlyInAnyOrder(200, 409, 409, 409);
            assertThat(results)
                .filteredOn(result -> result.getStatus().value() == 409)
                .extracting(EntityExchangeResult::getResponseBody)
                .allSatisfy(body -> assertThat(body).contains("not retryable"));
        } finally {
            executor.shutdownNow();
        }

        // the message reached the gateway, once
        assertThat(receive(queueProperties.gatewaySubmissionQueue())).isInstanceOf(MapMessage.class);
        assertThat(receive(queueProperties.gatewaySubmissionQueue(), Duration.ofSeconds(1)))
            .isNull();
        var transportStep = transportStepRepository.findByIdentifier(transportIdentifier);
        // the step of the fixture had one attempt
        assertThat(transportStep.numberOfAttempts()).isEqualTo(2);
    }

    @Test
    @WithTransportSteps
    @WithUsers
    void should_end_the_retry_on_the_same_transport_step_when_the_delivery_is_done() {
        // Given: a step whose delivery failed
        var transportIdentifier =
            "b0f19c4c-ac3e-438c-9951-8e3a5211fed4@connector.ecodex.eu_backend_alice";
        jdbcTemplate.update(
            "UPDATE connector_message_transport_steps SET status = 'FAILED' WHERE identifier = ?",
            transportIdentifier
        );
        var step = transportStepRepository.findByIdentifier(transportIdentifier);
        assertThat(step.status()).isEqualTo(FAILED);

        // When: it is retried, and the delivery listener delivers the message again
        retry(transportIdentifier).expectStatus().isOk();

        // Then: the result lands on the retried step, and no second step is created
        await().atMost(PROCESSING_TIMEOUT).ignoreExceptions().untilAsserted(() -> {
            var ended = transportStepRepository.findByIdentifier(transportIdentifier);
            assertThat(ended.status()).isEqualTo(READY_FOR_PULL);
            assertThat(ended.numberOfAttempts()).isEqualTo(step.numberOfAttempts() + 1);
        });
        assertThat(jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM connector_message_transport_steps "
                + "WHERE transported_message_identifier = ?",
            Integer.class, step.transportedMessageIdentifier()
        )).isOne();

        // and the step, which can be pulled again, can be retried again
        retry(transportIdentifier).expectStatus().isOk();
    }

    @Test
    @WithUsers
    void should_return_404_when_retrieving_transport_steps_for_non_existing_connector_message() {
        var transportIdentifier = "unknownTransportIdentifier@connector.ecodex.eu";
        apiClient.post()
                 .uri(buildUrl(transportIdentifier))
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().isNotFound();
    }

    private RestTestClient.ResponseSpec retry(String transportIdentifier) {
        return apiClient.post()
                        .uri(buildUrl(transportIdentifier))
                        .headers(asAdmin())
                        .exchange();
    }

    private String buildUrl(String identifier) {
        return "/api/v1/admin/transport-steps/%s/retry".formatted(identifier);
    }
}
