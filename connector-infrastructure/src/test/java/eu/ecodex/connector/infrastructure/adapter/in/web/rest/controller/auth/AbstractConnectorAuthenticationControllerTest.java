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

import eu.ecodex.connector.application.port.api.auth.ConnectorLoginUser;
import eu.ecodex.connector.application.port.api.auth.ConnectorLogoutUser;
import eu.ecodex.connector.application.port.api.auth.refreshtoken.ConnectorRefreshUserRefreshToken;
import eu.ecodex.connector.application.port.api.auth.user.ConnectorUpdateUserPasswordAtFirstLogin;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.AbstractWebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * Base class of the tests of the endpoints of {@link ConnectorAuthenticationController}.
 *
 * <p>The tests mock the same use cases, which are declared here.
 */
@WebMvcTest(ConnectorAuthenticationController.class)
abstract class AbstractConnectorAuthenticationControllerTest extends AbstractWebMvcTest {
    @MockitoBean
    protected ConnectorUpdateUserPasswordAtFirstLogin updateUserPasswordAtFirstLogin;
    @MockitoBean
    protected ConnectorLoginUser loginUser;
    @MockitoBean
    protected ConnectorLogoutUser logoutUser;
    @MockitoBean
    protected ConnectorRefreshUserRefreshToken userRefreshToken;
}
