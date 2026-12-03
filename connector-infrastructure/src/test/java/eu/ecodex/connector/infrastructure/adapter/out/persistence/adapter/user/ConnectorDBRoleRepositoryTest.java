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
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.ecodex.connector.application.port.spi.auth.role.ConnectorRoleRepository;
import eu.ecodex.connector.application.port.spi.exception.ConnectorRoleReferencedException;
import eu.ecodex.connector.domain.model.user.ConnectorRole;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.AbstractUserDataRepositoryTest;
import jakarta.persistence.PersistenceException;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@SuppressWarnings("ALL")
@DisplayName("ConnectorDBRoleRepository")
class ConnectorDBRoleRepositoryTest extends AbstractUserDataRepositoryTest {
    @Autowired
    private ConnectorRoleRepository repository;

    @Nested
    @DisplayName("save a role")
    class Save {
        @Test
        void should_create_a_new_role() {
            var saved = repository.save(ConnectorRole.builder().name("ROLE_NEW").build());
            flushAndClear();

            assertThat(saved.uuid()).isNotBlank();
            assertThat(repository.findByUuid(saved.uuid()))
                .get()
                .extracting(ConnectorRole::name)
                .isEqualTo("ROLE_NEW");
        }

        @Test
        void should_rename_an_existing_role() {
            var role = givenRole("ROLE_OLD");
            flushAndClear();

            repository.save(ConnectorRole.builder().uuid(role.getUuid()).name("ROLE_NEW").build());
            flushAndClear();

            assertThat(repository.findByUuid(role.getUuid()))
                .get()
                .extracting(ConnectorRole::name)
                .isEqualTo("ROLE_NEW");
            assertThat(repository.findByName("ROLE_OLD")).isEmpty();
        }

        @Test
        void should_throw_when_the_name_is_already_used_by_another_role() {
            givenRole("ROLE_TAKEN");
            var role = givenRole("ROLE_OTHER");
            flushAndClear();

            assertThatThrownBy(() -> {
                repository.save(
                    ConnectorRole.builder().uuid(role.getUuid()).name("ROLE_TAKEN").build());
                flushAndClear();
            }).isInstanceOf(PersistenceException.class);
        }

        @Test
        void should_throw_when_the_role_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.save(null));
        }
    }

    @Nested
    @DisplayName("find by uuid")
    class FindByUuid {
        @Test
        void should_find_the_role() {
            var role = givenRole("ROLE_FIND");
            flushAndClear();

            assertThat(repository.findByUuid(role.getUuid()))
                .get()
                .extracting(ConnectorRole::name, ConnectorRole::uuid)
                .containsExactly("ROLE_FIND", role.getUuid());
        }

        @Test
        void should_return_empty_when_the_uuid_is_unknown() {
            assertThat(repository.findByUuid("unknown")).isEmpty();
        }

        @Test
        void should_throw_when_the_uuid_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.findByUuid(null));
        }
    }

    @Nested
    @DisplayName("find by name")
    class FindByName {
        @Test
        void should_find_the_role() {
            var role = givenRole("ROLE_FIND");
            flushAndClear();

            assertThat(repository.findByName("ROLE_FIND"))
                .get()
                .extracting(ConnectorRole::uuid)
                .isEqualTo(role.getUuid());
        }

        @Test
        void should_return_empty_when_the_name_is_unknown() {
            assertThat(repository.findByName("ROLE_UNKNOWN")).isEmpty();
        }

        @Test
        void should_throw_when_the_name_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.findByName(null));
        }
    }

    @Nested
    @DisplayName("find all")
    class FindAll {
        @Test
        void should_return_all_the_roles() {
            givenRole("ROLE_ONE");
            givenRole("ROLE_TWO");
            flushAndClear();

            assertThat(repository.findAll())
                .extracting(ConnectorRole::name)
                .contains("ROLE_ONE", "ROLE_TWO")
                .hasSize((int) roleJpaRepository.count());
        }
    }

    @Nested
    @DisplayName("find by name in")
    class FindByNameIn {
        @Test
        void should_return_only_the_roles_with_one_of_the_names() {
            givenRole("ROLE_ONE");
            givenRole("ROLE_TWO");
            givenRole("ROLE_THREE");
            flushAndClear();

            assertThat(repository.findByNameIn(Set.of("ROLE_ONE", "ROLE_THREE", "ROLE_UNKNOWN")))
                .extracting(ConnectorRole::name)
                .containsExactlyInAnyOrder("ROLE_ONE", "ROLE_THREE");
        }

        @Test
        void should_return_an_empty_set_when_no_name_is_given() {
            givenRole("ROLE_ONE");
            flushAndClear();

            assertThat(repository.findByNameIn(Set.of())).isEmpty();
        }

        @Test
        void should_throw_when_the_names_are_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.findByNameIn(null));
        }
    }

    @Nested
    @DisplayName("has users")
    class HasUsers {
        @Test
        void should_return_true_when_a_user_holds_the_role() {
            var role = givenRole("ROLE_USED");
            givenUser("someone", role);
            flushAndClear();

            assertThat(repository.hasUsers(role.getUuid())).isTrue();
        }

        @Test
        void should_return_false_when_no_user_holds_the_role() {
            var role = givenRole("ROLE_UNUSED");
            flushAndClear();

            assertThat(repository.hasUsers(role.getUuid())).isFalse();
        }

        @Test
        void should_return_false_when_the_role_is_unknown() {
            assertThat(repository.hasUsers("unknown")).isFalse();
        }

        @Test
        void should_throw_when_the_uuid_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.hasUsers(null));
        }
    }

    @Nested
    @DisplayName("delete by uuid")
    class DeleteByUuid {
        @Test
        void should_delete_the_role() {
            var role = givenRole("ROLE_DELETE");
            flushAndClear();

            repository.deleteByUuid(role.getUuid());
            flushAndClear();

            assertThat(repository.findByUuid(role.getUuid())).isEmpty();
        }

        @Test
        void should_not_fail_when_the_role_is_unknown() {
            repository.deleteByUuid("unknown");
            flushAndClear();
        }

        @Test
        void should_throw_a_dedicated_exception_when_a_user_holds_the_role() {
            var role = givenRole("ROLE_REFERENCED");
            givenUser("someone", role);
            flushAndClear();

            assertThatThrownBy(() -> repository.deleteByUuid(role.getUuid()))
                .isInstanceOf(ConnectorRoleReferencedException.class);
        }

        @Test
        void should_throw_when_the_uuid_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.deleteByUuid(null));
        }
    }
}
