/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.port.api.link.ConnectorFindLinkPartner;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorBackendClientPrincipal;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorBackendClientVerifier;
import eu.ecodex.connector.link.LinkPartnerTestFixtures;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@SuppressWarnings("DataFlowIssue")
@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorBackendClientVerifier")
public class ConnectorBackendClientVerifierTest {
    @Mock
    private ConnectorFindLinkPartner findLinkPartner;

    private ConnectorBackendClientVerifier verifier;

    @BeforeEach
    void setUp() {
        verifier = new ConnectorBackendClientVerifier(findLinkPartner);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void should_return_the_backend_client_name() {
        when(findLinkPartner.findByCertificateDn("cn=alice"))
            .thenReturn(LinkPartnerTestFixtures.createAliceBackendLinkPartner());

        var name = verifier.getBackendClient("cn=alice");

        assertThat(name).isEqualTo("backend_alice");
    }

    @Test
    void should_fail_when_the_certificate_dn_is_null() {
        assertThrows(
            NullPointerException.class,
            () -> verifier.getBackendClient(null)
        );
    }

    @Test
    void should_return_the_authenticated_backend_client() {
        SecurityContextHolder.getContext().setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(
                new ConnectorBackendClientPrincipal("backend_alice"), null, java.util.List.of()
            )
        );

        assertThat(verifier.getAuthenticatedBackendClient()).isEqualTo("backend_alice");
    }

    @Test
    void should_fail_when_the_request_is_not_authenticated() {
        assertThrows(
            AuthenticationCredentialsNotFoundException.class,
            () -> verifier.getAuthenticatedBackendClient()
        );
    }

    @Test
    void should_fail_when_the_authenticated_principal_is_not_a_backend() {
        SecurityContextHolder.getContext().setAuthentication(
            UsernamePasswordAuthenticationToken.authenticated(
                "admin", null, java.util.List.of()
            )
        );

        assertThrows(
            AuthenticationCredentialsNotFoundException.class,
            () -> verifier.getAuthenticatedBackendClient()
        );
    }
}
