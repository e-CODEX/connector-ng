/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import eu.ecodex.connector.ConnectorUserTestFixtures;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.logout.ConnectorLogoutRequest;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

@AutoConfigureMockMvc(addFilters = false)
@Import(ConnectorLogoutControllerTest.WebSecurityTestConfig.class)
class ConnectorLogoutControllerTest extends AbstractConnectorAuthenticationControllerTest {
    @Test
    void should_log_the_user_out() {
        // Given
        var userPrincipal = ConnectorUserTestFixtures.createUserDetails();
        var refreshToken = "refresh-token-abc";
        var request = ConnectorLogoutRequest.builder().refreshToken(refreshToken).build();

        doNothing().when(logoutUser).execute(any(), any());

        // When
        authenticateAs(userPrincipal);
        apiClient.post()
                 .uri("/api/v1/auth/logout")
                 .contentType(MediaType.APPLICATION_JSON)
                 .accept(MediaType.APPLICATION_JSON)
                 .body(request)
                 .exchange()
                 .expectStatus().isNoContent();

        // Then
        verify(logoutUser).execute(userPrincipal.getUserId(), refreshToken);
        verifyNoMoreInteractions(
            loginUser, logoutUser, userRefreshToken,
            updateUserPasswordAtFirstLogin
        );
    }

    @TestConfiguration
    @EnableWebSecurity
    static class WebSecurityTestConfig {
    }
}
