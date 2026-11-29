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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.exception.linkpartner.ConnectorLinkPartnerException;
import eu.ecodex.connector.application.port.api.link.ConnectorFindLinkPartner;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorApiKeyAuthenticationFilter;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorBackendClientPrincipal;
import eu.ecodex.connector.link.LinkPartnerTestFixtures;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorApiKeyAuthenticationFilter")
public class ConnectorApiKeyAuthenticationFilterTest {
    @Mock
    private ConnectorFindLinkPartner findLinkPartner;
    @Mock
    private FilterChain chain;

    private ConnectorApiKeyAuthenticationFilter filter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        filter = new ConnectorApiKeyAuthenticationFilter(findLinkPartner);
        request = new MockHttpServletRequest("POST", "/api/v1/messages/outbound");
        response = new MockHttpServletResponse();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void should_authenticate_the_backend_owning_the_key() throws Exception {
        request.addHeader("X-Api-Key", " my-key ");
        when(findLinkPartner.findByApiKey("my-key"))
            .thenReturn(LinkPartnerTestFixtures.createAliceBackendLinkPartner());

        filter.doFilter(request, response, chain);

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getPrincipal())
            .isEqualTo(new ConnectorBackendClientPrincipal("backend_alice"));
        assertThat(authentication.getAuthorities())
            .extracting(Object::toString)
            .containsExactly("ROLE_BACKEND_CLIENT");
        verify(chain).doFilter(request, response);
    }

    @Test
    void should_leave_the_request_anonymous_when_the_key_is_not_usable() throws Exception {
        request.addHeader("X-Api-Key", "wrong");
        when(findLinkPartner.findByApiKey("wrong"))
            .thenThrow(new ConnectorLinkPartnerException("unknown"));

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(chain).doFilter(request, response);
    }

    @Test
    void should_ignore_the_request_without_key() throws Exception {
        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(findLinkPartner);
        verify(chain).doFilter(request, response);
    }

    @Test
    void should_ignore_a_blank_key() throws Exception {
        request.addHeader("X-Api-Key", "   ");

        filter.doFilter(request, response, chain);

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verifyNoInteractions(findLinkPartner);
    }
}
