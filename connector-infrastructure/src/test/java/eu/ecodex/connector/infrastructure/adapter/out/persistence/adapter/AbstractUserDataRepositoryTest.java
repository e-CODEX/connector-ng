/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter;

import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.user.ConnectorRefreshTokenEntity;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.user.ConnectorRoleEntity;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.user.ConnectorUserEntity;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.repository.auth.ConnectorUserJpaRepository;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.repository.auth.ConnectorUserRefreshTokenJpaRepository;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.repository.auth.ConnectorUserRoleJpaRepository;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;

public abstract class AbstractUserDataRepositoryTest extends AbstractRepositoryTest {
    @Autowired
    protected ConnectorUserRoleJpaRepository roleJpaRepository;
    @Autowired
    protected ConnectorUserJpaRepository userJpaRepository;
    @Autowired
    protected ConnectorUserRefreshTokenJpaRepository refreshTokenJpaRepository;

    /**
     * Creates a role.
     *
     * @param name the name of the role
     *
     * @return the saved role
     */
    protected ConnectorRoleEntity givenRole(String name) {
        return roleJpaRepository.saveAndFlush(ConnectorRoleEntity.builder().name(name).build());
    }

    /**
     * Creates an enabled user, who does not have to change the password.
     *
     * @param username the username, also used to build the email address
     * @param roles    the roles of the user
     *
     * @return the saved user
     */
    protected ConnectorUserEntity givenUser(String username, ConnectorRoleEntity... roles) {
        return givenUser(username, true, roles);
    }

    /**
     * Creates a user.
     *
     * @param username the username, also used to build the email address
     * @param enabled  whether the user is enabled
     * @param roles    the roles of the user
     *
     * @return the saved user
     */
    protected ConnectorUserEntity givenUser(
        String username,
        boolean enabled,
        ConnectorRoleEntity... roles) {
        return userJpaRepository.saveAndFlush(
            ConnectorUserEntity.builder()
                               .username(username)
                               .email(username + "@email.com")
                               .password("encoded")
                               .enabled(enabled)
                               .mustChangePassword(false)
                               .roles(new HashSet<>(Set.of(roles)))
                               .build()
        );
    }

    /**
     * Creates a refresh token that is not revoked.
     *
     * @param user      the owner of the token
     * @param token     the hashed token
     * @param expiresAt the expiry date
     *
     * @return the saved refresh token
     */
    protected ConnectorRefreshTokenEntity givenRefreshToken(
        ConnectorUserEntity user,
        String token,
        Instant expiresAt) {
        return givenRefreshToken(user, token, expiresAt, false);
    }

    /**
     * Creates a refresh token.
     *
     * @param user      the owner of the token
     * @param token     the hashed token
     * @param expiresAt the expiry date
     * @param revoked   whether the token is revoked
     *
     * @return the saved refresh token
     */
    protected ConnectorRefreshTokenEntity givenRefreshToken(
        ConnectorUserEntity user,
        String token,
        Instant expiresAt,
        boolean revoked) {
        return refreshTokenJpaRepository.saveAndFlush(
            ConnectorRefreshTokenEntity.builder()
                                       .token(token)
                                       .user(user)
                                       .expiresAt(expiresAt)
                                       .revoked(revoked)
                                       .revokedAt(revoked ? Instant.now() : null)
                                       .build()
        );
    }
}
