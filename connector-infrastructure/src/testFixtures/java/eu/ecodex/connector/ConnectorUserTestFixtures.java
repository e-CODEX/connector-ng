/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector;


import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.user.ConnectorUserDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.login.ConnectorUpdateUserPasswordRequest;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.user.ConnectorCreateUserRequest;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.user.ConnectorEditSelfRequest;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.user.ConnectorEditUserRequest;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.user.ConnectorEditUserRolesRequest;
import eu.ecodex.connector.infrastructure.adapter.out.auth.identity.ConnectorUserDetails;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.user.ConnectorRoleEntity;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.user.ConnectorUserEntity;
import eu.ecodex.connector.user.UserTestFixtures;
import java.util.Set;

/**
 * Builds the user entities, DTOs and requests used by the tests. The domain users and roles
 * are built by {@code UserTestFixtures}.
 */
public final class ConnectorUserTestFixtures {
    private ConnectorUserTestFixtures() {
    }


    public static ConnectorUserEntity createDefaultUserEntity() {
        return ConnectorUserEntity.builder()
            .uuid(UserTestFixtures.DEFAULT_UUID)
            .username(UserTestFixtures.DEFAULT_USERNAME)
            .email(UserTestFixtures.DEFAULT_EMAIL)
            .password(UserTestFixtures.DEFAULT_ENCODED_PASSWORD)
            .enabled(true)
            .mustChangePassword(false)
            .build();
    }

    public static ConnectorRoleEntity createDefaultAdminRoleEntity() {
        return ConnectorRoleEntity
            .builder()
            .name(UserTestFixtures.ADMIN_ROLE_NAME)
            .build();
    }

    public static ConnectorUserEntity createDefaultUserWithRolesEntity() {
        return ConnectorUserEntity.builder()
            .uuid(UserTestFixtures.DEFAULT_UUID)
            .username(UserTestFixtures.DEFAULT_USERNAME)
            .email(UserTestFixtures.DEFAULT_EMAIL)
            .password(UserTestFixtures.DEFAULT_ENCODED_PASSWORD)
            .enabled(true)
            .mustChangePassword(false)
            .roles(Set.of(createDefaultAdminRoleEntity()))
            .build();
    }

    public static ConnectorUserDto createUserDto() {
        return ConnectorUserDto.builder()
            .username(UserTestFixtures.DEFAULT_USERNAME)
            .uuid(UserTestFixtures.DEFAULT_UUID)
            .email(UserTestFixtures.DEFAULT_EMAIL)
            .enabled(true)
            .mustChangePassword(false)
            .build();
    }

    public static ConnectorUserDto createUserDtoWithRoles() {
        return ConnectorUserDto.builder()
            .username(UserTestFixtures.DEFAULT_USERNAME)
            .uuid(UserTestFixtures.DEFAULT_UUID)
            .email(UserTestFixtures.DEFAULT_EMAIL)
            .enabled(true)
            .mustChangePassword(false)
            .roles(Set.of("ROLE_ADMIN"))
            .build();
    }

    public static ConnectorCreateUserRequest createDefaultUserRequest() {
        return ConnectorCreateUserRequest.builder()
            .username(UserTestFixtures.DEFAULT_USERNAME)
            .email(UserTestFixtures.DEFAULT_EMAIL)
            .password("test_password")
            .enabled(true)
            .build();
    }

    public static ConnectorUpdateUserPasswordRequest createDefaultUpdateUserPasswordRequest() {
        return ConnectorUpdateUserPasswordRequest.builder()
            .refreshToken("refresh-token")
            .newPassword("test_password")
            .currentPassword("password")
            .build();
    }

    public static ConnectorUpdateUserPasswordRequest createDefaultUpdateUserShortPasswordRequest() {
        return ConnectorUpdateUserPasswordRequest.builder()
            .refreshToken("refresh-token")
            .newPassword("test")
            .currentPassword("password")
            .build();
    }

    public static ConnectorEditUserRequest createDefaultPatchUserRequest() {
        return ConnectorEditUserRequest.builder()
            .email(UserTestFixtures.DEFAULT_EMAIL)
            .enabled(Boolean.TRUE)
            .build();
    }

    public static ConnectorEditSelfRequest createDefaultPatchMeUserRequest() {
        return ConnectorEditSelfRequest.builder()
            .email("test_user_new@email.com")
            .build();
    }

    public static ConnectorEditUserRolesRequest createEditUserRolesRequest() {
        return ConnectorEditUserRolesRequest.builder()
            .roles(Set.of("ROLE_ADMIN", "ROLE_USER"))
            .build();
    }

    public static ConnectorEditUserRolesRequest createInvalidEditUserRolesRequest() {
        return ConnectorEditUserRolesRequest.builder()
            .roles(Set.of("INVALID_ROLE_ADMIN"))
            .build();
    }

    public static ConnectorCreateUserRequest createDefaultUserRequestWithRoles() {
        return ConnectorCreateUserRequest.builder()
            .username(UserTestFixtures.DEFAULT_USERNAME)
            .email(UserTestFixtures.DEFAULT_EMAIL)
            .password("test_password")
            .enabled(true)
            .roles(Set.of("ROLE_ADMIN"))
            .build();
    }

    public static ConnectorCreateUserRequest createUserRequest(String username,
                                                               String email,
                                                               String password) {
        return ConnectorCreateUserRequest.builder()
            .username(username)
            .email(email)
            .password(password)
            .enabled(true)
            .build();
    }

    public static ConnectorUserDetails createUserDetails() {
        return createUserDetails(null);
    }

    public static ConnectorUserDetails createUserDetails(String accessToken) {
        return new ConnectorUserDetails(UserTestFixtures.createDefaultUserWithRoles(), accessToken);
    }
}

