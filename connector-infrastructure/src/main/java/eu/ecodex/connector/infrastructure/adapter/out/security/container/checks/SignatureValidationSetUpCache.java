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

import eu.europa.esig.dss.spi.validation.CertificateVerifier;
import eu.europa.esig.dss.spi.x509.CertificateSource;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Keeps the objects the signature validation of a container needs, so that they are not rebuilt
 * for each message.
 *
 * <p>Loading a keystore or a truststore is expensive: it derives a key from the password and
 * parses every certificate. The objects are read-only once built, and can be shared between the
 * messages processed at the same time.
 *
 * <p>An entry is kept for a limited time, so that a keystore replaced on the disk is picked up
 * without a restart. It is identified by the content of the truststore of the business domain, so
 * that a truststore which is updated is used at once.
 */
final class SignatureValidationSetUpCache {
    private final Map<String, Entry> entries = new ConcurrentHashMap<>();
    private final Duration timeToLive;
    private final int maxEntries;
    private final Clock clock;

    SignatureValidationSetUpCache(Duration timeToLive, int maxEntries, Clock clock) {
        this.timeToLive = timeToLive;
        this.maxEntries = maxEntries;
        this.clock = clock;
    }

    /**
     * The objects needed to validate the signatures of a container.
     *
     * @param certificateSource   the certificates of the connector, or {@code null} when none is
     *                            configured
     * @param certificateVerifier the verifier of the certificates
     */
    record SetUp(CertificateSource certificateSource, CertificateVerifier certificateVerifier) {
    }

    private record Entry(SetUp setUp, Instant expiresAt) {
    }

    /**
     * Returns the set-up of the key, building it when it is missing or has expired. A failing
     * build is not kept: it is tried again with the next message.
     *
     * @param key    the identifier of the set-up
     * @param loader builds the set-up
     *
     * @return the set-up
     */
    SetUp get(String key, Supplier<SetUp> loader) {
        var now = clock.instant();

        var entry = entries.compute(key, (name, current) -> {
            if (current != null && current.expiresAt().isAfter(now)) {
                return current;
            }

            return new Entry(loader.get(), now.plus(timeToLive));
        });
        evictIfFull(now, key);

        return entry.setUp();
    }

    int size() {
        return entries.size();
    }

    private void evictIfFull(Instant now, String keptKey) {
        if (entries.size() <= maxEntries) {
            return;
        }

        entries.entrySet().removeIf(entry -> !entry.getValue().expiresAt().isAfter(now));

        while (entries.size() > maxEntries) {
            entries.entrySet()
                   .stream()
                   .filter(entry -> !entry.getKey().equals(keptKey))
                   .min(Comparator.comparing(entry -> entry.getValue().expiresAt()))
                   .ifPresentOrElse(oldest -> entries.remove(oldest.getKey()), entries::clear);
        }
    }

    /**
     * Returns a key identifying a truststore by its content, so that an updated truststore is
     * never served from an older entry.
     *
     * @param type     the type of the truststore
     * @param password the password of the truststore
     * @param content  the content of the truststore
     *
     * @return the key
     */
    static String keyOf(String type, String password, byte[] content) {
        try {
            var digest = MessageDigest.getInstance("SHA-256");
            digest.update(String.valueOf(type).getBytes(StandardCharsets.UTF_8));
            digest.update((byte) 0);
            digest.update(String.valueOf(password).getBytes(StandardCharsets.UTF_8));
            digest.update((byte) 0);
            digest.update(content == null ? new byte[0] : content);

            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
