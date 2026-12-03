/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.admin;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.BusinessMessageTestFixtures;
import eu.ecodex.connector.TransportStepFixtures;
import eu.ecodex.connector.application.exception.message.ConnectorMessageTransportStepNotFoundException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageTransportStepRetryException;
import eu.ecodex.connector.application.port.api.message.ConnectorRetrieveMessage;
import eu.ecodex.connector.application.port.api.transport.ConnectorListTransportSteps;
import eu.ecodex.connector.application.port.api.transport.ConnectorRetrieveTransportStepByTransportId;
import eu.ecodex.connector.application.port.api.transport.ConnectorRetryTransportStep;
import eu.ecodex.connector.domain.model.paging.ConnectorPageResult;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.AbstractWebMvcTest;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.admin.transport.ConnectorMessageTransportStepAdminController;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.message.ConnectorMessageDetailDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.transport.ConnectorMessageTransportStepDto;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@DisplayName("ConnectorMessageTransportStepAdminController")
@WebMvcTest(ConnectorMessageTransportStepAdminController.class)
public class ConnectorMessageTransportStepAdminControllerTest extends AbstractWebMvcTest {
    private static final String URL = "/api/v1/admin/transport-steps";
    private static final String RETRY_URL = "/api/v1/admin/transport-steps/%s/retry";
    private static final String RETRIEVE_URL = "/api/v1/admin/transport-steps/%s/message";

    @MockitoBean
    private ConnectorListTransportSteps listTransportSteps;
    @MockitoBean
    private ConnectorRetrieveTransportStepByTransportId retrieveTransportStep;
    @MockitoBean
    private ConnectorRetrieveMessage retrieveMessage;
    @MockitoBean
    private ConnectorRetryTransportStep retryTransportStep;

    @Nested
    @DisplayName("Retry a transport step")
    class RetryTransportStep {
        private static final String TRANSPORT_ID =
            "1c544c2e-7e60-4647-a4b2-c3c89958b2a7@connector.ecodex.eu";

        @Test
        void should_return_404_when_not_found_transport_step() {
            doThrow(ConnectorMessageTransportStepNotFoundException.class)
                .when(retryTransportStep).execute(TRANSPORT_ID);

            apiClient.post()
                     .uri(RETRY_URL.formatted(TRANSPORT_ID))
                     .exchange()
                     .expectStatus().isNotFound()
                     .expectHeader().contentType(MediaType.APPLICATION_JSON);
        }

        @Test
        void should_return_409_when_not_transport_step_is_not_retryable() {
            doThrow(ConnectorMessageTransportStepRetryException.class)
                .when(retryTransportStep).execute(TRANSPORT_ID);

            apiClient.post()
                     .uri(RETRY_URL.formatted(TRANSPORT_ID))
                     .exchange()
                     .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                     .expectHeader().contentType(MediaType.APPLICATION_JSON);
        }

        @Test
        void should_return_200_when_retry_transport_step_is_successful() {
            doNothing().when(retryTransportStep).execute(anyString());

            apiClient.post()
                     .uri(RETRY_URL.formatted(TRANSPORT_ID))
                     .exchange()
                     .expectStatus().isOk();
        }
    }

    @Nested
    @DisplayName("list transport steps")
    class ListTransportSteps {
        @Test
        void should_return_200_with_the_paged_transport_steps() {
            var pageResult = new ConnectorPageResult<>(
                List.of(TransportStepFixtures.createTransportStepWithEvidenceMessage()), 1, 1, 1
            );

            when(listTransportSteps.execute(any())).thenReturn(pageResult);

            apiClient.get()
                     .uri(uri -> uri.path(URL)
                                    .queryParam("page", "0")
                                    .queryParam("size", "20")
                                    .build())
                     .exchange()
                     .expectStatus().isOk()
                     .expectHeader().contentType(MediaType.APPLICATION_JSON)
                     .expectBody(new ParameterizedTypeReference<ConnectorPageResult<ConnectorMessageTransportStepDto>>() { })
                     .value(page -> {
                         assertThat(page.totalElements()).isEqualTo(1);
                         assertThat(page.totalPages()).isEqualTo(1);
                         assertThat(page.size()).isEqualTo(1);
                         assertThat(page.content()).hasSize(1);
                     });
        }
    }

    @Nested
    @DisplayName("retrieve transport steps transported message")
    class RetrieveTransportStepsTransportedMessage {
        private static final String TRANSPORT_ID =
            "1c544c2e-7e60-4647-a4b2-c3c89958b2a7@connector.ecodex.eu";
        private static final String TRANSPORTED_MESSAGE_ID =
            "223caef9-cae9-4387-a38c-ad4879f94b4e@connector.ecodex.eu";

        @Test
        void should_return_200_with_found_transport_step_transported_evidence_message() {
            when(retrieveTransportStep.execute(TRANSPORT_ID))
                .thenReturn(TransportStepFixtures.createTransportStepWithEvidenceMessage());

            apiClient.get()
                     .uri(RETRIEVE_URL.formatted(TRANSPORT_ID))
                     .exchange()
                     .expectStatus().isOk()
                     .expectHeader().contentType(MediaType.APPLICATION_JSON)
                     .expectBody(ConnectorMessageDetailDto.class)
                     .value(message -> {
                         assertThat(message.identifier()).isEqualTo(TRANSPORTED_MESSAGE_ID);
                         assertThat(message.isBusiness()).isFalse();
                     });
        }

        @Test
        void should_return_200_with_found_transport_step_transported_business_message() {
            when(retrieveTransportStep.execute(TRANSPORT_ID))
                .thenReturn(TransportStepFixtures.createTransportStepWithBusinessMessage());
            when(retrieveMessage.execute(any()))
                .thenReturn(BusinessMessageTestFixtures.createValidatedInboundMessage());

            apiClient.get()
                     .uri(RETRIEVE_URL.formatted(TRANSPORT_ID))
                     .exchange()
                     .expectStatus().isOk()
                     .expectHeader().contentType(MediaType.APPLICATION_JSON)
                     .expectBody(ConnectorMessageDetailDto.class)
                     .value(message -> {
                         assertThat(message.identifier()).isEqualTo(TRANSPORTED_MESSAGE_ID);
                         assertThat(message.isBusiness()).isTrue();
                     });
        }

        @Test
        void should_return_404_with_not_found_transport_step() {
            doThrow(ConnectorMessageTransportStepNotFoundException.class)
                .when(retrieveTransportStep).execute(TRANSPORT_ID);

            apiClient.get()
                     .uri(RETRIEVE_URL.formatted(TRANSPORT_ID))
                     .exchange()
                     .expectStatus().isNotFound()
                     .expectHeader().contentType(MediaType.APPLICATION_JSON);
        }
    }
}
