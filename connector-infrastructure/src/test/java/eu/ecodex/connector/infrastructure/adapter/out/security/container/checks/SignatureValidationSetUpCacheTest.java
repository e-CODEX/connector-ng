/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.security.container.checks;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import eu.europa.esig.dss.spi.validation.CertificateVerifier;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("SignatureValidationSetUpCache")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
class SignatureValidationSetUpCacheTest {
    private final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-05T10:00:00Z"));
    private final Clock clock = new Clock() {
        @Override
        public java.time.ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now.get();
        }
    };
    private final AtomicInteger builds = new AtomicInteger();
    private final SignatureValidationSetUpCache cache =
        new SignatureValidationSetUpCache(Duration.ofMinutes(10), 2, clock);

    private SignatureValidationSetUpCache.SetUp build() {
        builds.incrementAndGet();
        return new SignatureValidationSetUpCache.SetUp(null, mock(CertificateVerifier.class));
    }

    @Test
    void should_build_the_set_up_once_for_a_key() {
        var first = cache.get("a", this::build);
        var second = cache.get("a", this::build);

        assertThat(second).isSameAs(first);
        assertThat(builds).hasValue(1);
    }

    @Test
    void should_build_a_set_up_for_each_key() {
        cache.get("a", this::build);
        cache.get("b", this::build);

        assertThat(builds).hasValue(2);
    }

    @Test
    void should_build_the_set_up_again_once_it_has_expired() {
        var first = cache.get("a", this::build);
        now.set(now.get().plus(Duration.ofMinutes(10)));

        var second = cache.get("a", this::build);

        assertThat(second).isNotSameAs(first);
        assertThat(builds).hasValue(2);
    }

    @Test
    void should_keep_a_set_up_until_it_expires() {
        cache.get("a", this::build);
        now.set(now.get().plus(Duration.ofMinutes(9)));
        cache.get("a", this::build);

        assertThat(builds).hasValue(1);
    }

    @Test
    void should_not_keep_a_failed_build() {
        assertThatThrownBy(() -> cache.get("a", () -> {
            throw new IllegalStateException("keystore unreadable");
        })).isInstanceOf(IllegalStateException.class);

        cache.get("a", this::build);

        assertThat(builds).hasValue(1);
        assertThat(cache.size()).isEqualTo(1);
    }

    @Test
    void should_not_hold_more_entries_than_its_limit() {
        for (var key : new String[] {"a", "b", "c", "d"}) {
            now.set(now.get().plusSeconds(1));
            cache.get(key, this::build);
        }

        assertThat(cache.size()).isLessThanOrEqualTo(2);
    }

    @Test
    void should_identify_a_truststore_by_its_content() {
        var key = SignatureValidationSetUpCache.keyOf("PKCS12", "secret", new byte[] {1, 2});

        assertThat(SignatureValidationSetUpCache.keyOf("PKCS12", "secret", new byte[] {1, 2}))
            .isEqualTo(key);
        assertThat(SignatureValidationSetUpCache.keyOf("PKCS12", "secret", new byte[] {1, 3}))
            .isNotEqualTo(key);
        assertThat(SignatureValidationSetUpCache.keyOf("PKCS12", "other", new byte[] {1, 2}))
            .isNotEqualTo(key);
        assertThat(SignatureValidationSetUpCache.keyOf("JKS", "secret", new byte[] {1, 2}))
            .isNotEqualTo(key);
    }
}
