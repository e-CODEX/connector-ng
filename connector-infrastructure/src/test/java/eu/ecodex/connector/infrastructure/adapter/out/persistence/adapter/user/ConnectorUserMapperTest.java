/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import eu.ecodex.connector.domain.model.user.ConnectorRole;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.user.ConnectorRoleEntity;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.user.ConnectorUserEntity;
import java.time.Instant;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("ConnectorUserMapper")
class ConnectorUserMapperTest {
    private static final Instant CREATED_AT = Instant.parse("2026-01-01T10:00:00Z");
    private static final Instant UPDATED_AT = Instant.parse("2026-02-01T10:00:00Z");

    private ConnectorRoleEntity roleEntity() {
        var role = new ConnectorRoleEntity();
        role.setUuid("role-uuid");
        role.setName(ConnectorRole.DEFAULT_ADMIN_ROLE);
        return role;
    }

    private ConnectorUserEntity userEntity() {
        var user = new ConnectorUserEntity();
        user.setUuid("user-uuid");
        user.setUsername("jane");
        user.setPassword("encoded");
        user.setEmail("jane@example.org");
        user.setEnabled(true);
        user.setMustChangePassword(true);
        user.setRoles(Set.of(roleEntity()));
        return user;
    }

    @Nested
    @DisplayName("to domain")
    class ToDomain {
        @Test
        void should_map_the_fields_of_the_user() {
            var user = ConnectorUserMapper.toDomain(userEntity());

            assertThat(user.uuid()).isEqualTo("user-uuid");
            assertThat(user.username()).isEqualTo("jane");
            assertThat(user.password()).isEqualTo("encoded");
            assertThat(user.email()).isEqualTo("jane@example.org");
            assertThat(user.enabled()).isTrue();
            assertThat(user.mustChangePassword()).isTrue();
        }

        @Test
        void should_map_the_roles_of_the_user() {
            var user = ConnectorUserMapper.toDomain(userEntity());

            assertThat(user.roles())
                .extracting(ConnectorRole::name)
                .containsExactly(ConnectorRole.DEFAULT_ADMIN_ROLE);
            assertThat(user.roles())
                .extracting(ConnectorRole::uuid)
                .containsExactly("role-uuid");
        }

        @Test
        void should_map_the_roles_to_an_empty_set_when_the_entity_has_none() {
            var entity = userEntity();
            entity.setRoles(null);

            assertThat(ConnectorUserMapper.toDomain(entity).roles()).isEmpty();
        }

        @Test
        void should_map_a_user_without_roles() {
            var entity = userEntity();
            entity.setRoles(Set.of());

            assertThat(ConnectorUserMapper.toDomain(entity).roles()).isEmpty();
        }

        @Test
        void should_throw_when_the_entity_is_null() {
            assertThrows(NullPointerException.class, () -> ConnectorUserMapper.toDomain(null));
        }
    }

    @Nested
    @DisplayName("to domain roles")
    class ToDomainRoles {
        @Test
        void should_map_the_roles() {
            var roles = ConnectorUserMapper.toDomainRoles(userEntity());

            assertThat(roles).hasSize(1);
            assertThat(roles.iterator().next().isDefaultAdminRole()).isTrue();
        }

        @Test
        void should_return_an_empty_set_when_the_entity_has_no_roles() {
            var entity = userEntity();
            entity.setRoles(null);

            assertThat(ConnectorUserMapper.toDomainRoles(entity)).isEmpty();
        }

        @Test
        void should_throw_when_the_entity_is_null() {
            assertThrows(
                NullPointerException.class,
                () -> ConnectorUserMapper.toDomainRoles(null)
            );
        }
    }
}
