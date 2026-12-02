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

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.ecodex.connector.application.port.api.transport.ConnectorListPendingTransportStepsIds;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorBackendClientVerifier;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.transport.ConnectorMessageTransportStepController;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@DisplayName("ConnectorMessageTransportStepController")
@WebMvcTest(ConnectorMessageTransportStepController.class)
public class ConnectorMessageTransportStepControllerTest extends AbstractWebMvcTest {
    private static final String URL = "/api/v1/transport-steps/pending";
    private static final String BACKEND_NAME = "backend_alice";

    @MockitoBean
    private ConnectorBackendClientVerifier backendClientVerifier;
    @MockitoBean
    private ConnectorListPendingTransportStepsIds listPendingTransportStepsIds;

    @Autowired
    private MockMvc mockMvc;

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
}
