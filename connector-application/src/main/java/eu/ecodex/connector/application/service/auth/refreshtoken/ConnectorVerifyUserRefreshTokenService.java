/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.auth.refreshtoken;

import eu.ecodex.connector.application.exception.user.ConnectorUserBadCredentialsException;
import eu.ecodex.connector.application.port.api.auth.refreshtoken.ConnectorVerifyUserRefreshToken;
import eu.ecodex.connector.application.port.query.auth.ConnectorRefreshToken;
import eu.ecodex.connector.application.port.spi.auth.accesstoken.ConnectorAuthenticationTokenProvider;
import eu.ecodex.connector.application.port.spi.auth.refreshtoken.ConnectorRefreshTokenRepository;
import java.time.Clock;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * Service implementation for managing and refreshing user authentication tokens.
 * This service handles the creation, verification, revocation, and refreshing of
 * {@link ConnectorRefreshToken} objects.
 *
 * <p>Responsibilities include:
 * - Generating new refresh tokens for authenticated users.
 * - Validating and verifying the status of refresh tokens, including expiration and revocation.
 * - Revoking tokens explicitly when needed.
 * - Generating new access tokens for users via the refresh token process.
 *
 * <p>Dependencies:
 * - {@link ConnectorRefreshTokenRepository}: Used for CRUD operations on refresh tokens.
 * - {@link ConnectorAuthenticationTokenProvider}: Provides mechanisms for generating new access
 * tokens.
 */
@Slf4j
@Service
public class ConnectorVerifyUserRefreshTokenService implements ConnectorVerifyUserRefreshToken {
    private final ConnectorRefreshTokenRepository repository;
    private final ConnectorAuthenticationTokenProvider authenticationTokenProvider;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param repository                  the repository of the refresh tokens
     * @param authenticationTokenProvider the provider of the authentication tokens settings
     * @param clock                       the clock giving the current time
     */
    public ConnectorVerifyUserRefreshTokenService(
        ConnectorRefreshTokenRepository repository,
        ConnectorAuthenticationTokenProvider authenticationTokenProvider,
        Clock clock) {
        this.repository = repository;
        this.authenticationTokenProvider = authenticationTokenProvider;
        this.clock = clock;
    }

    @Override
    public ConnectorRefreshToken execute(@NonNull String refreshToken) {
        if (!StringUtils.hasText(refreshToken)) {
            throw new ConnectorUserBadCredentialsException("Invalid refresh token");
        }
        var hashToken = ConnectorRefreshTokenGenerator.hash(refreshToken);
        var foundToken = repository.findByTokenHashed(hashToken)
            .orElseThrow(() -> new ConnectorUserBadCredentialsException("Invalid refresh token"));

        if (foundToken.user().uuid() == null) {
            throw new ConnectorUserBadCredentialsException("Invalid refresh token");
        }

        // a disabled user must not get new tokens, whatever the state of its refresh token
        if (!foundToken.user().enabled()) {
            throw new ConnectorUserBadCredentialsException("Invalid refresh token");
        }

        if (foundToken.revoked()) {
            revokeAllWhenReused(foundToken);
            throw new ConnectorUserBadCredentialsException("Refresh token revoked");
        }

        if (!foundToken.expiresAt().isAfter(clock.instant())) {
            throw new ConnectorUserBadCredentialsException("Refresh token expired");
        }
        return foundToken;
    }

    /**
     * A refresh token is revoked as soon as it is replaced, so presenting it again later means that
     * a copy of it exists: it may have been stolen. Every session of the user is then ended, which
     * also ends the one of the thief. A token presented again right after its replacement is only
     * refused, as a client may legitimately retry after a lost response.
     */
    private void revokeAllWhenReused(ConnectorRefreshToken revokedToken) {
        var now = clock.instant();
        var revokedAt = revokedToken.revokedAt();
        var graceEnd = revokedAt == null
            ? null : revokedAt.plus(authenticationTokenProvider.getRefreshTokenReuseGrace());

        if (graceEnd != null && !now.isAfter(graceEnd)) {
            return;
        }

        var userUuid = revokedToken.user().uuid();
        repository.revokeByUserUuid(userUuid, now);
        log.warn("A revoked refresh token of the user {} was presented again: "
            + "all its refresh tokens were revoked", userUuid);
    }
}
