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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.port.query.auth.ConnectorUserAuthenticationResult;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.login.ConnectorLoginRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class ConnectorLoginControllerTest extends AbstractConnectorAuthenticationControllerTest {
    @Test
    void should_return_the_tokens_of_the_user() {
        // Given
        var username = "username";
        var password = "pwd";
        var request = ConnectorLoginRequest.builder().username(username).password(password).build();
        var expected = ConnectorUserAuthenticationResult.builder()
                                                        .accessToken("access-token")
                                                        .refreshToken("refresh-token")
                                                        .build();

        when(loginUser.execute(any(), any())).thenReturn(expected);

        // When
        var result = apiClient.post()
                              .uri("/api/v1/auth/login")
                              .contentType(MediaType.APPLICATION_JSON)
                              .body(request)
                              .exchange()
                              .expectStatus()
                              .isOk()
                              .returnResult(ConnectorUserAuthenticationResult.class);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getResponseBody()).isNotNull();
        assertThat(result.getResponseBody()).isEqualTo(expected);

        verify(loginUser).execute(username, password);
        verifyNoMoreInteractions(
            loginUser, logoutUser, userRefreshToken,
            updateUserPasswordAtFirstLogin
        );
    }
}
