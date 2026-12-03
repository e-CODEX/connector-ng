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

import eu.ecodex.connector.application.exception.role.ConnectorRoleNotFoundException;
import eu.ecodex.connector.application.exception.user.ConnectorUserNotFoundException;
import eu.ecodex.connector.application.port.spi.auth.user.ConnectorUserRepository;
import eu.ecodex.connector.domain.model.user.ConnectorRole;
import eu.ecodex.connector.domain.model.user.ConnectorUser;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.AbstractUserDataRepositoryTest;
import java.time.Instant;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

@SuppressWarnings("ALL")
@DisplayName("ConnectorDBUserRepository")
class ConnectorDBUserRepositoryTest extends AbstractUserDataRepositoryTest {
    @Autowired
    private ConnectorUserRepository repository;

    private static ConnectorUser.ConnectorUserBuilder user(String username) {
        return ConnectorUser.builder()
            .username(username)
            .email(username + "@email.com")
            .password("encoded")
            .enabled(true);
    }

    private static Set<String> roleNames(ConnectorUser user) {
        return user.roles().stream().map(ConnectorRole::name).collect(Collectors.toSet());
    }

    @Nested
    @DisplayName("save a user")
    class Save {
        @Test
        void should_create_a_new_user_with_its_roles() {
            var admin = givenRole("ROLE_ADMIN_TEST");
            flushAndClear();

            var saved = repository.save(user("new_user")
                .roles(Set.of(ConnectorRole.builder().name(admin.getName()).build()))
                .mustChangePassword(true)
                .build());
            flushAndClear();

            var found = repository.findByUuid(saved.uuid()).orElseThrow();
            assertThat(found.username()).isEqualTo("new_user");
            assertThat(found.email()).isEqualTo("new_user@email.com");
            assertThat(found.password()).isEqualTo("encoded");
            assertThat(found.enabled()).isTrue();
            assertThat(found.mustChangePassword()).isTrue();
            assertThat(roleNames(found)).containsExactly("ROLE_ADMIN_TEST");
            assertThat(found.createdAt()).isNotNull();
        }

        @Test
        void should_update_an_existing_user_and_replace_its_roles() {
            var oldRole = givenRole("ROLE_OLD");
            givenRole("ROLE_NEW");
            var existing = givenUser("before", oldRole);
            flushAndClear();

            repository.save(user("after")
                .uuid(existing.getUuid())
                .enabled(false)
                .mustChangePassword(true)
                .roles(Set.of(ConnectorRole.builder().name("ROLE_NEW").build()))
                .build());
            flushAndClear();

            var found = repository.findByUuid(existing.getUuid()).orElseThrow();
            assertThat(found.username()).isEqualTo("after");
            assertThat(found.enabled()).isFalse();
            assertThat(found.mustChangePassword()).isTrue();
            assertThat(roleNames(found)).containsExactly("ROLE_NEW");
            assertThat(repository.findByUsername("before")).isEmpty();
        }

        @Test
        void should_throw_when_a_role_does_not_exist() {
            givenRole("ROLE_KNOWN");
            flushAndClear();

            var user = user("someone").roles(Set.of(
                ConnectorRole.builder().name("ROLE_KNOWN").build(),
                ConnectorRole.builder().name("ROLE_UNKNOWN").build())).build();

            assertThatThrownBy(() -> repository.save(user))
                .isInstanceOf(ConnectorRoleNotFoundException.class)
                .hasMessageContaining("ROLE_UNKNOWN")
                .hasMessageNotContaining("ROLE_KNOWN");
        }

        @Test
        void should_throw_when_the_username_is_already_used() {
            givenUser("taken");
            flushAndClear();

            assertThatThrownBy(
                () -> repository.save(user("taken").email("other@email.com").build())
            ).isInstanceOf(DataIntegrityViolationException.class);
        }

        @Test
        void should_throw_when_the_user_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.save(null));
        }
    }

    @Nested
    @DisplayName("find by uuid")
    class FindByUuid {
        @Test
        void should_find_the_user_with_its_roles() {
            var user = givenUser("someone", givenRole("ROLE_ONE"), givenRole("ROLE_TWO"));
            flushAndClear();

            var found = repository.findByUuid(user.getUuid());

            assertThat(found).isPresent();
            assertThat(roleNames(found.get())).containsExactlyInAnyOrder("ROLE_ONE", "ROLE_TWO");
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
    @DisplayName("find by username")
    class FindByUsername {
        @Test
        void should_find_the_user_even_when_it_is_disabled() {
            givenUser("disabled_user", false);
            flushAndClear();

            assertThat(repository.findByUsername("disabled_user"))
                .get()
                .extracting(ConnectorUser::enabled)
                .isEqualTo(false);
        }

        @Test
        void should_return_empty_when_the_username_is_unknown() {
            assertThat(repository.findByUsername("unknown")).isEmpty();
        }

        @Test
        void should_throw_when_the_username_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.findByUsername(null));
        }
    }

    @Nested
    @DisplayName("find by username and active")
    class FindByUsernameAndActive {
        @Test
        void should_find_an_enabled_user_when_asking_for_the_enabled_ones() {
            givenUser("enabled_user", true);
            flushAndClear();

            assertThat(repository.findByUsernameAndActive("enabled_user", true)).isPresent();
            assertThat(repository.findByUsernameAndActive("enabled_user", false)).isEmpty();
        }

        @Test
        void should_find_a_disabled_user_only_when_asking_for_the_disabled_ones() {
            givenUser("disabled_user", false);
            flushAndClear();

            assertThat(repository.findByUsernameAndActive("disabled_user", true)).isEmpty();
            assertThat(repository.findByUsernameAndActive("disabled_user", false)).isPresent();
        }

        @Test
        void should_throw_when_the_username_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findByUsernameAndActive(null, true));
        }
    }

    @Nested
    @DisplayName("find all users")
    class FindAllUsers {
        @Test
        void should_return_all_the_users() {
            givenUser("one");
            givenUser("two", false);
            flushAndClear();

            assertThat(repository.findAllUsers())
                .extracting(ConnectorUser::username)
                .contains("one", "two")
                .hasSize((int) userJpaRepository.count());
        }
    }

    @Nested
    @DisplayName("delete by uuid")
    class DeleteByUuid {
        @Test
        void should_delete_the_user_and_its_refresh_tokens() {
            var user = givenUser("to_delete");
            var other = givenUser("other");
            givenRefreshToken(user, "token-deleted", Instant.now().plusSeconds(3600));
            givenRefreshToken(other, "token-kept", Instant.now().plusSeconds(3600));
            flushAndClear();

            repository.deleteByUuid(user.getUuid());
            flushAndClear();

            assertThat(repository.findByUuid(user.getUuid())).isEmpty();
            assertThat(refreshTokenJpaRepository.findByToken("token-deleted")).isEmpty();
            assertThat(refreshTokenJpaRepository.findByToken("token-kept")).isPresent();
        }

        @Test
        void should_not_delete_the_roles_of_the_user() {
            var role = givenRole("ROLE_KEPT");
            var user = givenUser("to_delete", role);
            flushAndClear();

            repository.deleteByUuid(user.getUuid());
            flushAndClear();

            assertThat(roleJpaRepository.findByUuid(role.getUuid())).isPresent();
        }

        @Test
        void should_throw_when_the_user_is_unknown() {
            assertThatThrownBy(() -> repository.deleteByUuid("unknown"))
                .isInstanceOf(ConnectorUserNotFoundException.class);
        }

        @Test
        void should_throw_when_the_uuid_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.deleteByUuid(null));
        }
    }

    @Nested
    @DisplayName("exists")
    class Exists {
        @Test
        void should_tell_whether_a_uuid_is_known() {
            var user = givenUser("someone");
            flushAndClear();

            assertThat(repository.existsByUuid(user.getUuid())).isTrue();
            assertThat(repository.existsByUuid("unknown")).isFalse();
        }

        @Test
        void should_tell_whether_a_username_is_known() {
            givenUser("someone");
            flushAndClear();

            assertThat(repository.existsByUsername("someone")).isTrue();
            assertThat(repository.existsByUsername("unknown")).isFalse();
        }

        @Test
        void should_tell_whether_an_email_is_known() {
            givenUser("someone");
            flushAndClear();

            assertThat(repository.existsByEmail("someone@email.com")).isTrue();
            assertThat(repository.existsByEmail("unknown@email.com")).isFalse();
        }

        @Test
        void should_not_count_the_excluded_user_when_checking_a_username() {
            var user = givenUser("someone");
            var other = givenUser("other");
            flushAndClear();

            assertThat(repository.existsByUsernameAndUuidNot("someone", user.getUuid()))
                .isFalse();
            assertThat(repository.existsByUsernameAndUuidNot("someone", other.getUuid()))
                .isTrue();
            assertThat(repository.existsByUsernameAndUuidNot("unknown", other.getUuid()))
                .isFalse();
        }

        @Test
        void should_not_count_the_excluded_user_when_checking_an_email() {
            var user = givenUser("someone");
            var other = givenUser("other");
            flushAndClear();

            assertThat(repository.existsByEmailAndUuidNot("someone@email.com", user.getUuid()))
                .isFalse();
            assertThat(repository.existsByEmailAndUuidNot("someone@email.com", other.getUuid()))
                .isTrue();
            assertThat(repository.existsByEmailAndUuidNot("unknown@email.com", other.getUuid()))
                .isFalse();
        }

        @Test
        void should_throw_when_an_argument_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.existsByUuid(null));
            assertThatNullPointerException().isThrownBy(() -> repository.existsByUsername(null));
            assertThatNullPointerException().isThrownBy(() -> repository.existsByEmail(null));
            assertThatNullPointerException()
                .isThrownBy(() -> repository.existsByUsernameAndUuidNot(null, "uuid"));
            assertThatNullPointerException()
                .isThrownBy(() -> repository.existsByUsernameAndUuidNot("username", null));
            assertThatNullPointerException()
                .isThrownBy(() -> repository.existsByEmailAndUuidNot(null, "uuid"));
            assertThatNullPointerException()
                .isThrownBy(() -> repository.existsByEmailAndUuidNot("email", null));
        }
    }

    @Nested
    @DisplayName("find the enabled users of a role for update")
    class FindEnabledByRoleNameForUpdate {
        @Test
        void should_return_only_the_enabled_users_holding_the_role() {
            var admin = givenRole("ROLE_ADMIN_TEST");
            var other = givenRole("ROLE_OTHER");
            givenUser("enabled_admin", admin);
            givenUser("disabled_admin", false, admin);
            givenUser("enabled_other", other);
            givenUser("both", admin, other);
            flushAndClear();

            assertThat(repository.findEnabledByRoleNameForUpdate("ROLE_ADMIN_TEST"))
                .extracting(ConnectorUser::username)
                .containsExactlyInAnyOrder("enabled_admin", "both");
        }

        @Test
        void should_return_an_empty_list_when_no_user_holds_the_role() {
            givenRole("ROLE_EMPTY");
            flushAndClear();

            assertThat(repository.findEnabledByRoleNameForUpdate("ROLE_EMPTY")).isEmpty();
            assertThat(repository.findEnabledByRoleNameForUpdate("ROLE_UNKNOWN")).isEmpty();
        }

        @Test
        void should_throw_when_the_role_name_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findEnabledByRoleNameForUpdate(null));
        }
    }
}
