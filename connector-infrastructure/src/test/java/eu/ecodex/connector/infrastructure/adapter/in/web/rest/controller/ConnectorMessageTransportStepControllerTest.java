/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.ecodex.connector.application.exception.message.ConnectorLinkPartnerNotOwnerException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageTransportStepAnswerException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageTransportStepNotFoundException;
import eu.ecodex.connector.application.port.api.transport.ConnectorAckMessageTransportStep;
import eu.ecodex.connector.application.port.api.transport.ConnectorListPendingTransportStepsIds;
import eu.ecodex.connector.application.port.api.transport.command.UpdateMessageTransportCommand;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorBackendClientVerifier;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.transport.ConnectorMessageTransportStepController;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@DisplayName("ConnectorMessageTransportStepController")
@WebMvcTest(ConnectorMessageTransportStepController.class)
public class ConnectorMessageTransportStepControllerTest extends AbstractWebMvcTest {
    private static final String URL = "/api/v1/transport-steps/pending";
    private static final String ACK_URL = "/api/v1/transport-steps/{identifier}/acknowledge";
    private static final String STEP_ID = "step-1@connector.ecodex.eu_backend_alice";
    private static final String BACKEND_NAME = "backend_alice";
    private static final String FAILURE = """
        {"status": "FAILURE", "errors": [
          {"label": "REJECTED", "details": "unknown party", "source": "backend"}
        ]}
        """;

    @MockitoBean
    private ConnectorBackendClientVerifier backendClientVerifier;
    @MockitoBean
    private ConnectorListPendingTransportStepsIds listPendingTransportStepsIds;
    @MockitoBean
    private ConnectorAckMessageTransportStep ackMessageTransportStep;

    @Autowired
    private MockMvc mockMvc;

    private ResultActions acknowledge(String body)
        throws Exception {
        return mockMvc.perform(
            post(ACK_URL, STEP_ID).contentType(MediaType.APPLICATION_JSON)
                                  .accept(MediaType.APPLICATION_JSON)
                                  .content(body)
        );
    }

    @Nested
    @DisplayName("listing the pending transport steps")
    class ListThePendingTransportSteps {
        @Test
        void should_list_the_pending_transport_steps_of_the_authenticated_backend()
            throws Exception {
            when(backendClientVerifier.getAuthenticatedBackendClient()).thenReturn(BACKEND_NAME);
            when(listPendingTransportStepsIds.execute(BACKEND_NAME))
                .thenReturn(List.of("step-1", "step-2"));

            mockMvc.perform(get(URL).accept(MediaType.APPLICATION_JSON))
                   .andExpect(status().isOk())
                   .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                   .andExpect(jsonPath("$", hasSize(2)))
                   .andExpect(jsonPath("$[0]").value("step-1"))
                   .andExpect(jsonPath("$[1]").value("step-2"));

            verify(listPendingTransportStepsIds).execute(BACKEND_NAME);
        }

        @Test
        void should_return_an_empty_list_when_nothing_is_pending() throws Exception {
            when(backendClientVerifier.getAuthenticatedBackendClient()).thenReturn(BACKEND_NAME);
            when(listPendingTransportStepsIds.execute(BACKEND_NAME)).thenReturn(List.of());

            mockMvc.perform(get(URL).accept(MediaType.APPLICATION_JSON))
                   .andExpect(status().isOk())
                   .andExpect(jsonPath("$", hasSize(0)));
        }
    }

    @Nested
    @DisplayName("when the request is not authenticated as a backend")
    class WhenNotAuthenticatedAsABackend {
        @Test
        void should_not_list_anything_when_the_request_is_not_authenticated_as_a_backend() {
            when(backendClientVerifier.getAuthenticatedBackendClient())
                .thenThrow(new AuthenticationCredentialsNotFoundException("not a backend"));

            assertThatThrownBy(() -> mockMvc.perform(get(URL).accept(MediaType.APPLICATION_JSON)))
                .hasRootCauseInstanceOf(AuthenticationCredentialsNotFoundException.class);

            verifyNoInteractions(listPendingTransportStepsIds);
        }
    }

    @Nested
    @DisplayName("acknowledging a pulled transport step")
    class AcknowledgingAPulledTransportStep {
        @Nested
        @DisplayName("when the backend answers")
        class WhenTheBackendAnswers {
            @Test
            void should_mark_the_step_as_delivered_with_the_identifier_given_by_the_backend()
                throws Exception {
                when(backendClientVerifier.getAuthenticatedBackendClient())
                    .thenReturn(BACKEND_NAME);

                acknowledge("""
                                {"status": "SUCCESS", "assignedBackendMessageIdentifier": "backend-1"}
                                """)
                    .andExpect(status().isNoContent());

                var command = ArgumentCaptor.forClass(UpdateMessageTransportCommand.class);
                verify(ackMessageTransportStep).execute(eq(STEP_ID), command.capture());
                assertThat(command.getValue().linkPartnerName()).isEqualTo(BACKEND_NAME);
                assertThat(command.getValue().status())
                    .isEqualTo(ConnectorMessageTransportStatus.DELIVERED);
                assertThat(command.getValue().remoteMessageIdentifier()).isEqualTo("backend-1");
                assertThat(command.getValue().errors()).isNull();
            }

            @Test
            void should_mark_the_step_as_failed_with_the_errors_of_the_backend() throws Exception {
                when(backendClientVerifier.getAuthenticatedBackendClient())
                    .thenReturn(BACKEND_NAME);

                acknowledge(FAILURE).andExpect(status().isNoContent());

                var command = ArgumentCaptor.forClass(UpdateMessageTransportCommand.class);
                verify(ackMessageTransportStep).execute(eq(STEP_ID), command.capture());
                assertThat(command.getValue().status())
                    .isEqualTo(ConnectorMessageTransportStatus.FAILED);
                assertThat(command.getValue().remoteMessageIdentifier()).isNull();
                assertThat(command.getValue().errors()).singleElement().satisfies(error -> {
                    assertThat(error.label()).isEqualTo("REJECTED");
                    assertThat(error.details()).isEqualTo("unknown party");
                    assertThat(error.source()).isEqualTo("backend");
                });
            }
        }

        @Nested
        @DisplayName("when the acknowledgement is invalid")
        class WhenTheAcknowledgementIsInvalid {
            private static Stream<Arguments> invalidAcknowledgements() {
                var error = "{\"label\": \"REJECTED\", \"details\": \"unknown party\", "
                    + "\"source\": \"backend\"}";

                return Stream.of(
                    Arguments.of("a missing status", "{}"),
                    Arguments.of("an unknown status", "{\"status\": \"MAYBE\"}"),
                    Arguments.of("a success without an identifier", "{\"status\": \"SUCCESS\"}"),
                    Arguments.of(
                        "a success with a blank identifier",
                        "{\"status\": \"SUCCESS\", \"assignedBackendMessageIdentifier\": \" \"}"
                    ),
                    Arguments.of(
                        "a success with errors",
                        "{\"status\": \"SUCCESS\", \"assignedBackendMessageIdentifier\": \"backend-1\", "
                            + "\"errors\": [" + error + "]}"
                    ),
                    Arguments.of("a failure without errors", "{\"status\": \"FAILURE\"}"),
                    Arguments.of(
                        "a failure with no error",
                        "{\"status\": \"FAILURE\", \"errors\": []}"
                    ),
                    Arguments.of(
                        "a failure with a null error",
                        "{\"status\": \"FAILURE\", \"errors\": [null]}"
                    ),
                    Arguments.of(
                        "an error without any field",
                        "{\"status\": \"FAILURE\", \"errors\": [{}]}"
                    ),
                    Arguments.of(
                        "an error without a label",
                        "{\"status\": \"FAILURE\", \"errors\": [{\"details\": \"d\", \"source\": \"s\"}]}"
                    ),
                    Arguments.of(
                        "an error without details",
                        "{\"status\": \"FAILURE\", \"errors\": [{\"label\": \"l\", \"source\": \"s\"}]}"
                    ),
                    Arguments.of(
                        "an error without a source",
                        "{\"status\": \"FAILURE\", \"errors\": [{\"label\": \"l\", \"details\": \"d\"}]}"
                    ),
                    Arguments.of(
                        "an error with a blank label",
                        "{\"status\": \"FAILURE\", \"errors\": "
                            + "[{\"label\": \" \", \"details\": \"d\", \"source\": \"s\"}]}"
                    )
                );
            }

            @ParameterizedTest(name = "{0}")
            @MethodSource(
                "invalidAcknowledgements"
            )
            void should_refuse_an_invalid_acknowledgement(String description, String body)
                throws Exception {
                acknowledge(body).andExpect(status().isBadRequest());

                verifyNoInteractions(ackMessageTransportStep);
            }

            @Test
            void should_refuse_a_body_which_is_not_json() throws Exception {
                acknowledge("not json").andExpect(status().isBadRequest());

                verifyNoInteractions(ackMessageTransportStep);
            }

            @Test
            void should_answer_400_when_the_connector_refuses_the_answer() throws Exception {
                when(backendClientVerifier.getAuthenticatedBackendClient())
                    .thenReturn(BACKEND_NAME);
                doThrow(new ConnectorMessageTransportStepAnswerException("Errors must be provided"))
                    .when(ackMessageTransportStep).execute(eq(STEP_ID), any());

                acknowledge(FAILURE)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value("Errors must be provided"));
            }
        }

        @Nested
        @DisplayName("when the transport step cannot be acknowledged")
        class WhenTheTransportStepCannotBeAcknowledged {
            private static final String SUCCESS =
                "{\"status\": \"SUCCESS\", \"assignedBackendMessageIdentifier\": \"backend-1\"}";

            @Test
            void should_answer_404_when_the_step_does_not_exist() throws Exception {
                when(backendClientVerifier.getAuthenticatedBackendClient())
                    .thenReturn(BACKEND_NAME);
                doThrow(new ConnectorMessageTransportStepNotFoundException("no such step"))
                    .when(ackMessageTransportStep).execute(eq(STEP_ID), any());

                acknowledge(SUCCESS).andExpect(status().isNotFound());
            }

            @Test
            void should_answer_404_without_telling_that_the_step_belongs_to_another_backend()
                throws Exception {
                when(backendClientVerifier.getAuthenticatedBackendClient())
                    .thenReturn(BACKEND_NAME);
                doThrow(new ConnectorLinkPartnerNotOwnerException("belongs to backend_bob"))
                    .when(ackMessageTransportStep).execute(eq(STEP_ID), any());

                acknowledge(SUCCESS)
                    .andExpect(status().isNotFound())
                    .andExpect(content().string(not(containsString("backend_bob"))));
            }

            @Test
            void should_not_acknowledge_when_the_request_is_not_authenticated_as_a_backend() {
                when(backendClientVerifier.getAuthenticatedBackendClient())
                    .thenThrow(new AuthenticationCredentialsNotFoundException("not a backend"));

                assertThatThrownBy(() -> acknowledge(SUCCESS))
                    .hasRootCauseInstanceOf(AuthenticationCredentialsNotFoundException.class);

                verifyNoInteractions(ackMessageTransportStep);
            }
        }
    }
}
