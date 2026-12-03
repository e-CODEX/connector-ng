/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.ConnectorUserTestFixtures;
import eu.ecodex.connector.application.exception.user.ConnectorUserNotFoundException;
import eu.ecodex.connector.application.port.api.auth.user.ConnectorEditUser;
import eu.ecodex.connector.application.port.api.auth.user.ConnectorRetrieveUserByIdentifier;
import eu.ecodex.connector.application.port.api.auth.user.ConnectorUpdateUserPassword;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.AbstractWebMvcTest;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.user.ConnectorUserDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.login.ConnectorUpdateUserPasswordRequest;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.user.ConnectorEditSelfRequest;
import eu.ecodex.connector.user.UserTestFixtures;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(ConnectorUserController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ConnectorUserControllerTest.WebSecurityTestConfig.class)
class ConnectorUserControllerTest extends AbstractWebMvcTest {
    private static final String URL = "/api/v1/auth/me";

    @MockitoBean
    private ConnectorEditUser editUser;
    @MockitoBean
    private ConnectorUpdateUserPassword updateUserPassword;
    @MockitoBean
    private ConnectorRetrieveUserByIdentifier retrieveUser;

    @Test
    void should_edit_the_password_of_the_user() {
        // Given
        var userPrincipal = ConnectorUserTestFixtures.createUserDetails();
        var userPasswordRequest =
            ConnectorUserTestFixtures.createDefaultUpdateUserPasswordRequest();

        doNothing().when(updateUserPassword).execute(any());

        // When
        authenticateAs(userPrincipal);
        apiClient.post()
                 .uri(URL.concat("/change-password"))
                 .contentType(MediaType.APPLICATION_JSON)
                 .accept(MediaType.APPLICATION_JSON)
                 .body(userPasswordRequest)
                 .exchange()
                 .expectStatus().isNoContent();

        // Then
        var connectorUser = UserTestFixtures.createDefaultUser();
        var userPasswordCommand = ConnectorUpdateUserPasswordRequest.from(
            connectorUser.uuid(),
            userPrincipal.accessToken(), userPasswordRequest
        );
        verify(updateUserPassword).execute(userPasswordCommand);

        assertNoMoreInteractions();
    }

    @Test
    void should_edit_the_user_data() {
        // Given
        var newEmail = "test_user_new@email.com";
        var connectorUser = UserTestFixtures.createDefaultUser()
                                                     .toBuilder().email(newEmail).build();
        var userPrincipal = ConnectorUserTestFixtures.createUserDetails();
        var editSelfRequest = ConnectorUserTestFixtures.createDefaultPatchMeUserRequest();
        var expected =
            ConnectorUserTestFixtures.createUserDto().toBuilder().email(newEmail).build();

        when(editUser.execute(any(), any())).thenReturn(connectorUser);

        // When
        authenticateAs(userPrincipal);
        var actual = apiClient.patch()
                              .uri(URL)
                              .contentType(MediaType.APPLICATION_JSON)
                              .accept(MediaType.APPLICATION_JSON)
                              .body(editSelfRequest)
                              .exchange()
                              .expectStatus().isOk()
                              .returnResult(ConnectorUserDto.class)
                              .getResponseBody();

        // Then
        assertThat(actual).isEqualTo(expected);

        var editUserCommand =
            ConnectorEditSelfRequest.toCommand(connectorUser.uuid(), editSelfRequest);
        verify(editUser).execute(connectorUser.uuid(), editUserCommand);

        assertNoMoreInteractions();
    }

    @Test
    void should_return_the_user_found() {
        // Given
        var connectorUser = UserTestFixtures.createDefaultUser();
        var connectorUserDto = ConnectorUserTestFixtures.createUserDto();
        var userPrincipal = ConnectorUserTestFixtures.createUserDetails();

        when(retrieveUser.execute(any())).thenReturn(connectorUser);

        // When
        authenticateAs(userPrincipal);
        var actual = apiClient.get()
                              .uri(URL)
                              .accept(MediaType.APPLICATION_JSON)
                              .exchange()
                              .expectStatus().isOk()
                              .returnResult(ConnectorUserDto.class)
                              .getResponseBody();

        // Then
        assertThat(actual).isEqualTo(connectorUserDto);

        verify(retrieveUser).execute(connectorUser.uuid());
        assertNoMoreInteractions();
    }

    @Test
    void should_return_404_when_the_user_is_not_found() {
        var userPrincipal = ConnectorUserTestFixtures.createUserDetails();

        when(retrieveUser.execute(any())).thenThrow(ConnectorUserNotFoundException.class);

        // When
        // Then
        authenticateAs(userPrincipal);
        apiClient.get()
                 .uri(URL)
                 .accept(MediaType.APPLICATION_JSON)
                 .exchange()
                 .expectStatus().isNotFound();
    }

    private void assertNoMoreInteractions() {
        verifyNoMoreInteractions(editUser, retrieveUser);
    }

    @TestConfiguration
    @EnableWebSecurity
    static class WebSecurityTestConfig {
    }
}
