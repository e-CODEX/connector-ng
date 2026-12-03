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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.ConnectorUserTestFixtures;
import eu.ecodex.connector.application.exception.user.ConnectorUserNotFoundException;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.user.ConnectorUserDto;
import eu.ecodex.connector.user.UserTestFixtures;
import org.junit.jupiter.api.Test;

class ConnectorRetrieveUserAdminControllerTest extends AbstractConnectorUserAdminControllerTest {
    @Test
    void should_return_the_user_found() {
        // Given
        var identifier = "uuid";
        var connectorUser = UserTestFixtures.createDefaultUser();

        when(connectorRetrieveUserByIdentifier.execute(any())).thenReturn(connectorUser);

        // When
        var response = apiClient.get()
                                .uri(URL + "/" + identifier)
                                .exchange()
                                .expectStatus()
                                .isOk()
                                .returnResult(ConnectorUserDto.class);

        // Then
        var responseBody = response.getResponseBody();
        assertThat(responseBody).isNotNull();
        assertThat(responseBody)
            .usingRecursiveComparison()
            .isEqualTo(ConnectorUserTestFixtures.createUserDto());

        verify(connectorRetrieveUserByIdentifier).execute(identifier);
        assertNoMoreInteractions();
    }

    @Test
    void should_return_404_when_the_user_is_not_found() {
        // Given
        var identifier = "uuid";
        when(connectorRetrieveUserByIdentifier.execute(any())).thenThrow(
            ConnectorUserNotFoundException.class);

        // When
        apiClient.get()
                 .uri(URL + "/" + identifier)
                 .exchange()
                 .expectStatus()
                 .isNotFound();

        // Then
        verify(connectorRetrieveUserByIdentifier).execute(identifier);
        assertNoMoreInteractions();
    }
}
