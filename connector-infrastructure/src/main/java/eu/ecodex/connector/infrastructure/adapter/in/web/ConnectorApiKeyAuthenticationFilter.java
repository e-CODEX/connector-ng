/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web;

import eu.ecodex.connector.application.exception.linkpartner.ConnectorLinkPartnerException;
import eu.ecodex.connector.application.port.api.link.ConnectorFindLinkPartner;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Authenticates a backend calling the REST API with the API key of its link partner.
 *
 * <p>The key is read from the {@value #HEADER} header and resolved to an enabled backend link
 * partner. On success the request is authenticated as a {@link ConnectorBackendClientPrincipal}
 * holding the {@code ROLE_BACKEND_CLIENT} authority. Otherwise, the request is left anonymous, so
 * the security chain answers {@code 401}. The key is never logged.
 */
@Slf4j
public class ConnectorApiKeyAuthenticationFilter extends OncePerRequestFilter {
    /**
     * Name of the header carrying the API key.
     */
    public static final String HEADER = "X-Api-Key";

    private final ConnectorFindLinkPartner findLinkPartner;

    public ConnectorApiKeyAuthenticationFilter(ConnectorFindLinkPartner findLinkPartner) {
        this.findLinkPartner = findLinkPartner;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        @NonNull HttpServletResponse response,
        @NonNull FilterChain filterChain) throws ServletException, IOException {
        var apiKey = request.getHeader(HEADER);

        if (StringUtils.hasText(apiKey)) {
            try {
                var linkPartner = findLinkPartner.findByApiKey(apiKey.trim());
                var authentication = UsernamePasswordAuthenticationToken.authenticated(
                    new ConnectorBackendClientPrincipal(linkPartner.name().name()),
                    null,
                    List.of(new SimpleGrantedAuthority(
                        "ROLE_" + ConnectorBackendClientPrincipal.ROLE))
                );
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (ConnectorLinkPartnerException ex) {
                SecurityContextHolder.clearContext();
                log.warn("Rejected a request with an unknown or unusable API key");
            }
        }

        filterChain.doFilter(request, response);
    }
}
