/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.ecodex.connector.application.exception.user.ConnectorUserNotFoundException;
import eu.ecodex.connector.application.port.query.auth.ConnectorRefreshToken;
import eu.ecodex.connector.application.port.spi.auth.refreshtoken.ConnectorRefreshTokenRepository;
import eu.ecodex.connector.domain.model.user.ConnectorRole;
import eu.ecodex.connector.domain.model.user.ConnectorUser;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.AbstractUserDataRepositoryTest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

@DisplayName("ConnectorDBRefreshTokenRepository")
class ConnectorDBRefreshTokenRepositoryTest extends AbstractUserDataRepositoryTest {
    private static final Instant NOW = Instant.now().truncatedTo(ChronoUnit.SECONDS);
    private static final Instant FUTURE = NOW.plus(1, ChronoUnit.DAYS);
    private static final Instant PAST = NOW.minus(1, ChronoUnit.DAYS);

    @Autowired
    private ConnectorRefreshTokenRepository repository;

    private static ConnectorUser domainUser(String uuid) {
        return ConnectorUser.builder().uuid(uuid).username("ignored").build();
    }

    @Nested
    @DisplayName("save a refresh token")
    class Save {
        @Test
        void should_save_the_refresh_token_of_the_user() {
            var user = givenUser("someone");
            flushAndClear();

            var saved = repository.save(ConnectorRefreshToken.builder()
                .token("hashed-token")
                .user(domainUser(user.getUuid()))
                .expiresAt(FUTURE)
                .build());
            flushAndClear();

            assertThat(saved.token()).isEqualTo("hashed-token");
            var found = repository.findByTokenHashed("hashed-token").orElseThrow();
            assertThat(found.user().uuid()).isEqualTo(user.getUuid());
            assertThat(found.expiresAt()).isEqualTo(FUTURE);
            assertThat(found.revoked()).isFalse();
            assertThat(found.revokedAt()).isNull();
        }

        @Test
        void should_save_a_revoked_refresh_token() {
            var user = givenUser("someone");
            flushAndClear();

            repository.save(ConnectorRefreshToken.builder()
                .token("revoked-token")
                .user(domainUser(user.getUuid()))
                .expiresAt(FUTURE)
                .revoked(true)
                .revokedAt(NOW)
                .build());
            flushAndClear();

            var found = repository.findByTokenHashed("revoked-token").orElseThrow();
            assertThat(found.revoked()).isTrue();
            assertThat(found.revokedAt()).isEqualTo(NOW);
        }

        @Test
        void should_throw_when_the_token_is_already_stored() {
            var user = givenUser("someone");
            givenRefreshToken(user, "duplicate", FUTURE);
            flushAndClear();

            assertThatThrownBy(() -> repository.save(ConnectorRefreshToken.builder()
                .token("duplicate")
                .user(domainUser(user.getUuid()))
                .expiresAt(FUTURE)
                .build())).isInstanceOf(DataIntegrityViolationException.class);
        }

        @Test
        void should_throw_when_the_user_is_unknown() {
            var token = ConnectorRefreshToken.builder()
                .token("hashed-token")
                .user(domainUser("unknown"))
                .expiresAt(FUTURE)
                .build();

            assertThatThrownBy(() -> repository.save(token))
                .isInstanceOf(ConnectorUserNotFoundException.class);
        }

        @Test
        void should_throw_when_the_refresh_token_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.save(null));
        }
    }

    @Nested
    @DisplayName("find by hashed token")
    class FindByTokenHashed {
        @Test
        void should_return_the_token_with_its_user_and_the_roles_of_the_user() {
            var user = givenUser("someone", givenRole("ROLE_ONE"));
            givenRefreshToken(user, "hashed-token", FUTURE);
            flushAndClear();

            var found = repository.findByTokenHashed("hashed-token");

            assertThat(found).isPresent();
            assertThat(found.get().user().username()).isEqualTo("someone");
            assertThat(found.get().user().roles())
                .extracting(ConnectorRole::name)
                .containsExactly("ROLE_ONE");
            assertThat(found.get().createdAt()).isNotNull();
        }

        @Test
        void should_return_empty_when_the_token_is_unknown() {
            assertThat(repository.findByTokenHashed("unknown")).isEmpty();
        }

        @Test
        void should_throw_when_the_token_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findByTokenHashed(null));
        }
    }

    @Nested
    @DisplayName("delete a refresh token")
    class Delete {
        @Test
        void should_delete_the_refresh_token() {
            var user = givenUser("someone");
            givenRefreshToken(user, "to-delete", FUTURE);
            givenRefreshToken(user, "to-keep", FUTURE);
            flushAndClear();

            repository.delete(repository.findByTokenHashed("to-delete").orElseThrow());
            flushAndClear();

            assertThat(repository.findByTokenHashed("to-delete")).isEmpty();
            assertThat(repository.findByTokenHashed("to-keep")).isPresent();
        }

        @Test
        void should_do_nothing_when_the_refresh_token_is_not_stored() {
            var user = givenUser("someone");
            givenRefreshToken(user, "to-keep", FUTURE);
            flushAndClear();

            repository.delete(ConnectorRefreshToken.builder()
                .token("unknown")
                .user(domainUser(user.getUuid()))
                .expiresAt(FUTURE)
                .build());
            flushAndClear();

            assertThat(repository.findByTokenHashed("to-keep")).isPresent();
        }

        @Test
        void should_throw_when_the_refresh_token_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.delete(null));
        }
    }

    @Nested
    @DisplayName("find by user uuid and revoked")
    class FindByUserUuidAndRevoked {
        @Test
        void should_return_only_the_tokens_of_the_user_with_the_given_revoked_flag() {
            var user = givenUser("someone");
            givenRefreshToken(user, "active-1", FUTURE);
            givenRefreshToken(user, "active-2", FUTURE);
            givenRefreshToken(user, "revoked-1", FUTURE, true);
            var other = givenUser("other");
            givenRefreshToken(other, "active-other", FUTURE);
            flushAndClear();

            assertThat(repository.findByUserUuidAndRevoked(user.getUuid(), false))
                .extracting(ConnectorRefreshToken::token)
                .containsExactlyInAnyOrder("active-1", "active-2");
            assertThat(repository.findByUserUuidAndRevoked(user.getUuid(), true))
                .extracting(ConnectorRefreshToken::token)
                .containsExactly("revoked-1");
        }

        @Test
        void should_return_an_empty_list_when_the_user_has_no_matching_token() {
            var user = givenUser("someone");
            flushAndClear();

            assertThat(repository.findByUserUuidAndRevoked(user.getUuid(), false)).isEmpty();
            assertThat(repository.findByUserUuidAndRevoked("unknown", false)).isEmpty();
        }

        @Test
        void should_throw_when_the_uuid_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findByUserUuidAndRevoked(null, false));
        }
    }

    @Nested
    @DisplayName("revoke by user uuid")
    class RevokeByUserUuid {
        @Test
        void should_revoke_the_active_tokens_of_the_user_only() {
            var user = givenUser("someone");
            givenRefreshToken(user, "active-1", FUTURE);
            givenRefreshToken(user, "active-2", FUTURE);
            givenRefreshToken(user, "already-revoked", FUTURE, true);
            var other = givenUser("other");
            givenRefreshToken(other, "active-other", FUTURE);
            flushAndClear();

            var revoked = repository.revokeByUserUuid(user.getUuid(), NOW);
            flushAndClear();

            assertThat(revoked).isEqualTo(2);
            assertThat(repository.findByUserUuidAndRevoked(user.getUuid(), false)).isEmpty();
            assertThat(repository.findByTokenHashed("active-1").orElseThrow().revokedAt())
                .isEqualTo(NOW);
            assertThat(repository.findByTokenHashed("active-other").orElseThrow().revoked())
                .isFalse();
        }

        @Test
        void should_return_zero_when_the_user_has_no_active_token() {
            var user = givenUser("someone");
            flushAndClear();

            assertThat(repository.revokeByUserUuid(user.getUuid(), NOW)).isZero();
        }

        @Test
        void should_throw_when_an_argument_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.revokeByUserUuid(null, NOW));
            assertThatNullPointerException()
                .isThrownBy(() -> repository.revokeByUserUuid("uuid", null));
        }
    }

    @Nested
    @DisplayName("delete by user uuid")
    class DeleteByUserUuid {
        @Test
        void should_delete_all_the_tokens_of_the_user_only() {
            var user = givenUser("someone");
            var other = givenUser("other");
            givenRefreshToken(user, "active", FUTURE);
            givenRefreshToken(user, "revoked", FUTURE, true);
            givenRefreshToken(other, "other", FUTURE);
            flushAndClear();

            var deleted = repository.deleteByUserUuid(user.getUuid());
            flushAndClear();

            assertThat(deleted).isEqualTo(2);
            assertThat(repository.findByTokenHashed("active")).isEmpty();
            assertThat(repository.findByTokenHashed("revoked")).isEmpty();
            assertThat(repository.findByTokenHashed("other")).isPresent();
        }

        @Test
        void should_return_zero_when_the_user_is_unknown() {
            assertThat(repository.deleteByUserUuid("unknown")).isZero();
        }

        @Test
        void should_throw_when_the_uuid_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.deleteByUserUuid(null));
        }
    }

    @Nested
    @DisplayName("delete by expiry date before")
    class DeleteByExpiryDateBefore {
        @Test
        void should_delete_the_expired_tokens_whether_revoked_or_not() {
            var user = givenUser("someone");
            givenRefreshToken(user, "expired-active", PAST);
            givenRefreshToken(user, "expired-revoked", PAST, true);
            givenRefreshToken(user, "valid", FUTURE);
            flushAndClear();

            var deleted = repository.deleteByExpiryDateBefore(NOW);
            flushAndClear();

            assertThat(deleted).isEqualTo(2);
            assertThat(repository.findByTokenHashed("expired-active")).isEmpty();
            assertThat(repository.findByTokenHashed("expired-revoked")).isEmpty();
            assertThat(repository.findByTokenHashed("valid")).isPresent();
        }

        @Test
        void should_throw_when_the_date_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.deleteByExpiryDateBefore(null));
        }
    }

    @Nested
    @DisplayName("delete by revoked and expiry date before")
    class DeleteByRevokedAndExpiryDateBefore {
        @Test
        void should_delete_only_the_tokens_that_are_both_revoked_and_expired() {
            var user = givenUser("someone");
            givenRefreshToken(user, "expired-revoked", PAST, true);
            givenRefreshToken(user, "expired-active", PAST);
            givenRefreshToken(user, "valid-revoked", FUTURE, true);
            flushAndClear();

            var deleted = repository.deleteByRevokedAndExpiryDateBefore(NOW);
            flushAndClear();

            assertThat(deleted).isEqualTo(1);
            assertThat(repository.findByTokenHashed("expired-revoked")).isEmpty();
            assertThat(repository.findByTokenHashed("expired-active")).isPresent();
            assertThat(repository.findByTokenHashed("valid-revoked")).isPresent();
        }

        @Test
        void should_throw_when_the_date_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.deleteByRevokedAndExpiryDateBefore(null));
        }
    }
}
