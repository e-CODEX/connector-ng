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

import static org.mockito.Mockito.verifyNoMoreInteractions;

import eu.ecodex.connector.application.port.api.auth.user.ConnectorEditUser;
import eu.ecodex.connector.application.port.api.auth.user.ConnectorListUsers;
import eu.ecodex.connector.application.port.api.auth.user.ConnectorRegisterUser;
import eu.ecodex.connector.application.port.api.auth.user.ConnectorRemoveUser;
import eu.ecodex.connector.application.port.api.auth.user.ConnectorRetrieveUserByIdentifier;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.AbstractWebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Base class of the tests of the endpoints of {@link ConnectorUserAdminController}.
 *
 * <p>The tests of the endpoints share the same Spring context: they mock the same use cases, which
 * are declared here.
 */
@WebMvcTest(ConnectorUserAdminController.class)
abstract class AbstractConnectorUserAdminControllerTest extends AbstractWebMvcTest {
    protected static final String URL = "/api/v1/admin/users";

    @MockitoBean
    protected ConnectorRetrieveUserByIdentifier connectorRetrieveUserByIdentifier;
    @MockitoBean
    protected ConnectorRegisterUser connectorRegisterUser;
    @MockitoBean
    protected ConnectorEditUser connectorEditUser;
    @MockitoBean
    protected ConnectorRemoveUser connectorRemoveUser;
    @MockitoBean
    protected ConnectorListUsers connectorListUsers;

    /**
     * Checks that no use case has been called other than the ones the test already verified.
     */
    protected void assertNoMoreInteractions() {
        verifyNoMoreInteractions(
            connectorEditUser,
            connectorListUsers,
            connectorRemoveUser,
            connectorRegisterUser,
            connectorRetrieveUserByIdentifier
        );
    }
}
