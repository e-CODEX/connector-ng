/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.security.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ExpiringValue")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
class ExpiringValueTest {
    private final AtomicReference<Instant> now =
        new AtomicReference<>(Instant.parse("2026-12-05T10:00:00Z"));
    private final Clock clock = new Clock() {
        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now.get();
        }
    };
    private final AtomicInteger builds = new AtomicInteger();
    private final ExpiringValue<Integer> value =
        new ExpiringValue<>(Duration.ofMinutes(10), clock);

    private Integer build() {
        return builds.incrementAndGet();
    }

    @Test
    void should_build_the_value_once() {
        assertThat(value.get(this::build)).isEqualTo(1);
        assertThat(value.get(this::build)).isEqualTo(1);
        assertThat(builds).hasValue(1);
    }

    @Test
    void should_keep_the_value_until_it_expires() {
        value.get(this::build);
        now.set(now.get().plus(Duration.ofMinutes(9)));

        assertThat(value.get(this::build)).isEqualTo(1);
    }

    @Test
    void should_build_the_value_again_once_it_has_expired() {
        value.get(this::build);
        now.set(now.get().plus(Duration.ofMinutes(10)));

        assertThat(value.get(this::build)).isEqualTo(2);
    }

    @Test
    void should_not_keep_a_failed_build() {
        assertThatThrownBy(() -> value.get(() -> {
            throw new IllegalStateException("unreadable");
        })).isInstanceOf(IllegalStateException.class);

        assertThat(value.get(this::build)).isEqualTo(1);
    }

    @Test
    void should_build_the_value_once_for_concurrent_callers() throws InterruptedException {
        var threads = new Thread[8];
        for (var i = 0; i < threads.length; i++) {
            threads[i] = new Thread(() -> value.get(() -> {
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return build();
            }));
            threads[i].start();
        }
        for (var thread : threads) {
            thread.join();
        }

        assertThat(builds).hasValue(1);
    }
}
