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
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.login.ConnectorRefreshTokenRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class ConnectorRefreshTokenControllerTest extends AbstractConnectorAuthenticationControllerTest {
    @Test
    void should_refresh_the_token() {
        // Given
        var accessToken = "access-token";
        var refreshToken = "refresh-token";
        var request = ConnectorRefreshTokenRequest.builder()
                                                  .refreshToken(refreshToken)
                                                  .build();
        var expected = ConnectorUserAuthenticationResult.builder()
                                                        .accessToken(accessToken)
                                                        .refreshToken(refreshToken)
                                                        .build();

        when(userRefreshToken.execute(any())).thenReturn(expected);

        // When
        var result = apiClient.post()
                              .uri("/api/v1/auth/refresh")
                              .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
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

        verify(userRefreshToken).execute(refreshToken);
        verifyNoMoreInteractions(
            loginUser, logoutUser, userRefreshToken,
            updateUserPasswordAtFirstLogin
        );
    }
}
