/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.user;

import eu.ecodex.connector.domain.model.user.ConnectorRole;
import eu.ecodex.connector.domain.model.user.ConnectorRoleName;
import eu.ecodex.connector.domain.model.user.ConnectorUser;
import java.util.Set;

/**
 * Builds the users and roles used by the tests. The constants are shared with the fixtures that
 * build the entities, the DTOs and the requests of the same user.
 */
public final class UserTestFixtures {
    public static final String DEFAULT_UUID = "0ecd850c-3f8e-47a8-b95d-d56d336bb83a";
    public static final String DEFAULT_USERNAME = "test_user";
    public static final String DEFAULT_EMAIL = "test_user@email.com";
    public static final String DEFAULT_ENCODED_PASSWORD = "encoded";
    public static final String ADMIN_ROLE_NAME = "ROLE_".concat(ConnectorRoleName.ADMIN.name());

    private UserTestFixtures() {
    }

    public static ConnectorUser createDefaultUser() {
        return ConnectorUser.builder()
            .uuid(DEFAULT_UUID)
            .username(DEFAULT_USERNAME)
            .email(DEFAULT_EMAIL)
            .password(DEFAULT_ENCODED_PASSWORD)
            .enabled(true)
            .mustChangePassword(false)
            .build();
    }

    public static ConnectorUser createDefaultUserWithRoles() {
        return createDefaultUser()
            .toBuilder()
            .roles(Set.of(createDefaultAdminRole()))
            .build();
    }

    public static ConnectorRole createDefaultAdminRole() {
        return ConnectorRole
            .builder()
            .name(ADMIN_ROLE_NAME)
            .build();
    }
}
