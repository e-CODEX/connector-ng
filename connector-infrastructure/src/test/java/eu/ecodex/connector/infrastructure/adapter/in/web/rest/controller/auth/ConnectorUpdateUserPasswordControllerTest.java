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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import eu.ecodex.connector.ConnectorUserTestFixtures;
import eu.ecodex.connector.application.exception.user.ConnectorUserInvalidPasswordException;
import eu.ecodex.connector.application.port.api.auth.user.ConnectorUpdateUserPasswordCommand;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.login.ConnectorUpdateUserPasswordRequest;
import eu.ecodex.connector.infrastructure.adapter.out.auth.identity.ConnectorUserDetails;
import eu.ecodex.connector.user.UserTestFixtures;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

@AutoConfigureMockMvc(addFilters = false)
@Import(ConnectorUpdateUserPasswordControllerTest.WebSecurityTestConfig.class)
class ConnectorUpdateUserPasswordControllerTest
    extends AbstractConnectorAuthenticationControllerTest {
    private static final String URL = "/api/v1/auth/change-password";

    @Test
    void should_update_the_password() {
        // Given
        var accessToken = "access-token";
        var userPasswordRequest =
            ConnectorUserTestFixtures.createDefaultUpdateUserPasswordRequest();
        var connectorUser = UserTestFixtures.createDefaultUserWithRoles();
        var userPrincipal = new ConnectorUserDetails(connectorUser, accessToken);

        doNothing().when(updateUserPasswordAtFirstLogin).execute(any());

        // When
        authenticateAs(userPrincipal);
        apiClient.post()
                 .uri(URL)
                 .contentType(MediaType.APPLICATION_JSON)
                 .accept(MediaType.APPLICATION_JSON)
                 .body(userPasswordRequest)
                 .exchange()
                 .expectStatus().isNoContent();

        // Then
        var captor = ArgumentCaptor.forClass(ConnectorUpdateUserPasswordCommand.class);
        verify(updateUserPasswordAtFirstLogin).execute(captor.capture());

        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(
            ConnectorUpdateUserPasswordRequest.from(
                connectorUser.uuid(), accessToken,
                userPasswordRequest
            )
        );

        assertNoMoreInteractions();
    }

    @Test
    void should_return_400_when_the_password_is_invalid() {
        // Given
        var accessToken = "access-token";
        var userPasswordRequest =
            ConnectorUserTestFixtures.createDefaultUpdateUserPasswordRequest();
        var connectorUser = UserTestFixtures.createDefaultUserWithRoles();
        var userPrincipal = new ConnectorUserDetails(connectorUser, accessToken);

        doThrow(ConnectorUserInvalidPasswordException.class).when(
            updateUserPasswordAtFirstLogin).execute(
            any());

        // When
        authenticateAs(userPrincipal);
        apiClient.post()
                 .uri(URL)
                 .contentType(MediaType.APPLICATION_JSON)
                 .accept(MediaType.APPLICATION_JSON)
                 .body(userPasswordRequest)
                 .exchange()
                 .expectStatus().isBadRequest();

        // Then
        var captor = ArgumentCaptor.forClass(ConnectorUpdateUserPasswordCommand.class);
        verify(updateUserPasswordAtFirstLogin).execute(captor.capture());

        assertThat(captor.getValue()).usingRecursiveComparison().isEqualTo(
            ConnectorUpdateUserPasswordRequest.from(
                connectorUser.uuid(), accessToken,
                userPasswordRequest
            )
        );

        assertNoMoreInteractions();
    }

    @Test
    void should_return_400_when_the_new_password_is_too_short() {
        // Given
        var connectorUserRequest =
            ConnectorUserTestFixtures.createDefaultUpdateUserShortPasswordRequest();
        // When
        apiClient.post()
                 .uri(URL)
                 .contentType(MediaType.APPLICATION_JSON)
                 .accept(MediaType.APPLICATION_JSON)
                 .body(connectorUserRequest)
                 .exchange()
                 .expectStatus().isBadRequest();

        // Then
        assertNoMoreInteractions();
    }

    private void assertNoMoreInteractions() {
        verifyNoMoreInteractions(
            loginUser, logoutUser, updateUserPasswordAtFirstLogin,
            userRefreshToken
        );
    }

    @TestConfiguration
    @EnableWebSecurity
    static class WebSecurityTestConfig {
    }
}
