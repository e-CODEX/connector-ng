/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.admin.auth.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.ConnectorUserTestFixtures;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.user.ConnectorUserDto;
import eu.ecodex.connector.user.UserTestFixtures;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;

class ConnectorListUsersAdminControllerTest extends AbstractConnectorUserAdminControllerTest {
    @Test
    void should_return_all_the_users() {
        // Given
        var connectorUser = UserTestFixtures.createDefaultUser();
        when(connectorListUsers.execute()).thenReturn(List.of(connectorUser));

        // When
        var response = apiClient.get()
                                .uri(URL)
                                .exchange()
                                .expectStatus()
                                .isOk()
                                .returnResult(new ParameterizedTypeReference<List<ConnectorUserDto>>() {
                                });

        // Then
        var responseBody = response.getResponseBody();
        assertThat(responseBody).isNotNull();
        assertThat(responseBody)
            .usingRecursiveComparison()
            .isEqualTo(List.of(ConnectorUserTestFixtures.createUserDto()));

        verify(connectorListUsers).execute();
        assertNoMoreInteractions();
    }
}
