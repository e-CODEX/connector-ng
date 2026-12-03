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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

import eu.ecodex.connector.application.exception.user.ConnectorUserNotFoundException;
import org.junit.jupiter.api.Test;

class ConnectorRemoveUserAdminControllerTest extends AbstractConnectorUserAdminControllerTest {
    @Test
    void should_delete_the_user() {
        // Given
        var identifier = "uuid";

        doNothing().when(connectorRemoveUser).execute(any());

        // When
        apiClient.delete()
                 .uri(URL + "/" + identifier)
                 .exchange()
                 .expectStatus()
                 .isNoContent();

        // Then
        verify(connectorRemoveUser).execute(identifier);
        assertNoMoreInteractions();
    }

    @Test
    void should_return_404_when_the_user_is_not_found() {
        // Given
        var identifier = "uuid";

        doThrow(ConnectorUserNotFoundException.class).when(connectorRemoveUser).execute(any());

        // When
        apiClient.delete()
                 .uri(URL + "/" + identifier)
                 .exchange()
                 .expectStatus()
                 .isNotFound();

        // Then

        verify(connectorRemoveUser).execute(identifier);
        assertNoMoreInteractions();
    }
}
