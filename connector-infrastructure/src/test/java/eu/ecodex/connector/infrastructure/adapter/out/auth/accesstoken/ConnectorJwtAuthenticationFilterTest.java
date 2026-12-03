/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.auth.accesstoken;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.ConnectorUserTestFixtures;
import eu.ecodex.connector.infrastructure.adapter.out.auth.identity.ConnectorUserDetails;
import eu.ecodex.connector.user.UserTestFixtures;
import io.jsonwebtoken.MalformedJwtException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@ExtendWith(MockitoExtension.class)
class ConnectorJwtAuthenticationFilterTest {
    @Mock
    ConnectorJwtParser jwtTokenParser;
    @Mock
    UserDetailsService userDetailsService;

    @InjectMocks
    ConnectorJwtAuthenticationFilter filter;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;
    private MockFilterChain filterChain;

    @BeforeEach
    void setUp() {
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        filterChain = new MockFilterChain();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void should_continue_the_chain_without_authenticating_when_there_is_no_authorization_header()
        throws Exception {
        // Given
        // When
        filter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(filterChain.getRequest()).isEqualTo(request);

        verifyNoInteractions(jwtTokenParser, userDetailsService);
    }

    @Test
    void should_continue_the_chain_without_authenticating_when_the_header_is_not_a_bearer()
        throws Exception {
        // Given
        var token = "basic-token";
        request.addHeader(HttpHeaders.AUTHORIZATION, "Basic " + token);

        // When
        filter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(filterChain.getRequest()).isEqualTo(request);

        verifyNoInteractions(jwtTokenParser, userDetailsService);
    }

    @Test
    void should_not_authenticate_when_the_token_is_invalid() throws Exception {
        // Given
        var token = "expired-or-tampered-token";
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        var userDetails = ConnectorUserTestFixtures.createUserDetails();

        when(jwtTokenParser.extractUsername(any())).thenReturn(userDetails.getUsername());
        when(userDetailsService.loadUserByUsername(any())).thenReturn(userDetails);
        when(jwtTokenParser.isValidToken(token, userDetails)).thenReturn(false);

        // When
        filter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(filterChain.getRequest()).isEqualTo(request);

        verifyNoMoreInteractions(jwtTokenParser, userDetailsService);
    }

    @Test
    void should_clear_the_context_and_continue_when_the_token_is_malformed() throws Exception {
        // Given
        var token = "not-a-real-jwt";
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);

        when(jwtTokenParser.extractUsername(any())).thenThrow(
            new MalformedJwtException("bad token"));

        // When
        filter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(filterChain.getRequest()).isEqualTo(request);

        verifyNoMoreInteractions(jwtTokenParser, userDetailsService);
    }


    @Test
    void should_clear_the_context_and_continue_when_the_user_of_the_token_is_unknown()
        throws Exception {
        // Given
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer a-token");

        when(jwtTokenParser.extractUsername(any())).thenReturn("deleted-user");
        when(userDetailsService.loadUserByUsername("deleted-user"))
            .thenThrow(new UsernameNotFoundException("Unknown user"));

        // When
        filter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(filterChain.getRequest()).isEqualTo(request);
    }

    @Test
    void should_authenticate_when_the_token_is_valid() throws Exception {
        // Given
        var token = "valid-token";
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        var userDetails = ConnectorUserTestFixtures.createUserDetails();

        when(jwtTokenParser.extractUsername(token)).thenReturn("username");
        when(userDetailsService.loadUserByUsername("username")).thenReturn(userDetails);
        when(jwtTokenParser.isValidToken(token, userDetails)).thenReturn(true);

        // When
        filter.doFilterInternal(request, response, filterChain);

        // Then
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        assertThat(authentication).isNotNull();
        var userPrincipal = ConnectorUserTestFixtures.createUserDetails(token);
        assertThat(authentication.getPrincipal()).isEqualTo(userPrincipal);
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getAuthorities()).extracting("authority")
                                                   .containsExactly("ROLE_ADMIN");
        assertThat(filterChain.getRequest()).isEqualTo(request);

        verifyNoMoreInteractions(jwtTokenParser, userDetailsService);
    }

    private void givenUserMustChangePassword() {
        var connectorUser = UserTestFixtures.createDefaultUserWithRoles().toBuilder()
                                                     .mustChangePassword(true).build();
        var userDetails = new ConnectorUserDetails(connectorUser);
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + "t");

        when(jwtTokenParser.extractUsername("t")).thenReturn("username");
        when(userDetailsService.loadUserByUsername("username")).thenReturn(userDetails);
        when(jwtTokenParser.isValidToken("t", userDetails)).thenReturn(true);
    }

    @Test
    void should_refuse_any_request_while_the_user_must_change_its_password() throws Exception {
        // Given
        givenUserMustChangePassword();
        request.setMethod("GET");
        request.setRequestURI("/api/v1/admin/users");

        // When
        filter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        assertThat(filterChain.getRequest()).isNull();
    }

    @Test
    void should_refuse_a_get_on_change_password_while_the_password_is_pending() throws Exception {
        // Given
        givenUserMustChangePassword();
        request.setMethod("GET");
        request.setRequestURI("/api/v1/auth/change-password");

        // When
        filter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(filterChain.getRequest()).isNull();
    }

    @Test
    void should_refuse_a_path_traversal_look_alike_while_the_password_is_pending()
        throws Exception {
        // Given
        givenUserMustChangePassword();
        request.setMethod("POST");
        request.setRequestURI("/api/v1/auth/change-password/../../admin/users");

        // When
        filter.doFilterInternal(request, response, filterChain);

        // Then
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(filterChain.getRequest()).isNull();
    }

    @Test
    void should_allow_change_password_logout_and_me_while_the_password_is_pending()
        throws Exception {
        for (var call : new String[][]{
            {"POST", "/api/v1/auth/change-password"},
            {"POST", "/api/v1/auth/me/change-password"},
            {"POST", "/api/v1/auth/logout"},
            {"GET", "/api/v1/auth/me"},
            {"GET", "/api/v1/auth/me/"}
        }) {
            // Given
            SecurityContextHolder.clearContext();
            request = new MockHttpServletRequest(call[0], call[1]);
            response = new MockHttpServletResponse();
            filterChain = new MockFilterChain();
            org.mockito.Mockito.reset(jwtTokenParser, userDetailsService);
            givenUserMustChangePassword();

            // When
            filter.doFilterInternal(request, response, filterChain);

            // Then
            assertThat(response.getStatus()).as(call[1]).isEqualTo(200);
            assertThat(filterChain.getRequest()).as(call[1]).isEqualTo(request);
            assertThat(SecurityContextHolder.getContext().getAuthentication()).isNotNull();
        }
    }
}
