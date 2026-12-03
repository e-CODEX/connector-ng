/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.config.property.link;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * Detailed configuration properties for a link partner.
 *
 * <p>These properties are typically used in backend configurations and define endpoint and
 * security-related settings required to communicate with the partner system.
 */
@Getter
@Setter
public class LinkPartnerDetailProperties {
    @NotBlank
    private String encryptionAlias;

    @NotBlank
    private String certificateDn;

    @NotNull
    private URI pushAddress;

    private String pushProtocol;

    private Duration pushConnectTimeout;

    private Duration pushReadTimeout;

    /**
     * SHA-256 hashes (64 hexadecimal characters) of the API keys the backend can present, in the
     * {@code X-Api-Key} header, to call the REST endpoints of the connector. Several hashes allow
     * to rotate a key. Only the hash is configured: the key itself is never stored by the
     * connector. When empty, the backend cannot use the REST endpoints.
     */
    private List<@Pattern(regexp = "^[0-9a-fA-F]{64}$",
        message = "must be a SHA-256 hash of 64 hexadecimal characters") String> apiKeySha256 =
        new ArrayList<>();

    /**
     * Validates that the push address, when present, is an absolute {@code http} or {@code https}
     * URL with a host.
     *
     * <p>A {@code null} address is considered valid here, since {@link NotNull} on
     * {@link #pushAddress} already reports it.
     *
     * @return {@code true} if the push address is {@code null} or an absolute http(s) URL with a
     *     host, {@code false} otherwise
     */

    @AssertTrue(message = "push-address must be an absolute http(s) URL")
    public boolean isPushAddressValid() {
        return pushAddress == null
            || (pushAddress.getHost() != null
            && ("http".equalsIgnoreCase(pushAddress.getScheme())
            || "https".equalsIgnoreCase(pushAddress.getScheme())));
    }
}
