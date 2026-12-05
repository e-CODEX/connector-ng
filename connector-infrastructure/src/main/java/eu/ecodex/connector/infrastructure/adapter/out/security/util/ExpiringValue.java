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

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.function.Supplier;

/**
 * Keeps a value which is expensive to build, and builds it again once it has expired.
 *
 * <p>It is safe to use from several threads: the value is built by one thread at a time. A failing
 * build is not kept, so that the next call tries again.
 *
 * @param <T> the type of the value
 */
public final class ExpiringValue<T> {
    private final Duration timeToLive;
    private final Clock clock;
    private volatile Entry<T> entry;

    /**
     * Creates the holder.
     *
     * @param timeToLive how long a built value is kept
     * @param clock      the clock which tells when a value has expired
     */
    public ExpiringValue(Duration timeToLive, Clock clock) {
        this.timeToLive = timeToLive;
        this.clock = clock;
    }

    /**
     * Returns the value, building it when it has never been built or has expired.
     *
     * @param loader builds the value
     *
     * @return the value
     */
    public T get(Supplier<T> loader) {
        var current = entry;

        if (current != null && current.expiresAt().isAfter(clock.instant())) {
            return current.value();
        }

        synchronized (this) {
            current = entry;
            var now = clock.instant();

            if (current != null && current.expiresAt().isAfter(now)) {
                return current.value();
            }

            current = new Entry<>(loader.get(), now.plus(timeToLive));
            entry = current;

            return current.value();
        }
    }

    private record Entry<T>(T value, Instant expiresAt) {
    }
}
