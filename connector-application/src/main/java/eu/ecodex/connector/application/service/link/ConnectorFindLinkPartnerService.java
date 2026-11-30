/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.link;

import eu.ecodex.connector.application.exception.linkpartner.ConnectorLinkPartnerException;
import eu.ecodex.connector.application.port.api.link.ConnectorFindLinkPartner;
import eu.ecodex.connector.application.port.spi.link.ConnectorLinkPartnerProvider;
import eu.ecodex.connector.domain.model.link.ConnectorLinkType;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartner;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Default implementation of {@link ConnectorFindLinkPartner}.
 */
@Slf4j
@Service
public class ConnectorFindLinkPartnerService implements ConnectorFindLinkPartner {
    private final ConnectorLinkPartnerProvider linkPartnerProvider;

    public ConnectorFindLinkPartnerService(ConnectorLinkPartnerProvider linkPartnerProvider) {
        this.linkPartnerProvider = linkPartnerProvider;
    }

    @Override
    public ConnectorLinkPartner findByCertificateDn(@NonNull String certificateDn) {
        log.debug("Retrieving link partner by certificate DN: {}", certificateDn);
        var linkPartner = this.linkPartnerProvider.findByCertificateDn(
            certificateDn.toLowerCase());

        if (linkPartner == null) {
            throw new ConnectorLinkPartnerException(
                "No link partner found for certificateDn: " + certificateDn
            );
        }

        if (!linkPartner.enabled()) {
            log.warn("Link partner [{}] is disabled", linkPartner.name().name());
            throw new ConnectorLinkPartnerException(
                "Link partner is disabled for certificateDn: " + certificateDn
            );
        }

        return linkPartner;
    }

    @Override
    public ConnectorLinkPartner findByApiKey(@NonNull String apiKey) {
        var linkPartner = this.linkPartnerProvider.findByApiKeySha256(sha256Hex(apiKey));

        // the same answer whatever the reason, so the caller learns nothing about the keys
        if (linkPartner == null
            || !linkPartner.enabled()
            || linkPartner.type() != ConnectorLinkType.BACKEND) {
            if (linkPartner != null) {
                log.warn("Link partner [{}] cannot use its API key: it is disabled or is not a "
                             + "backend", linkPartner.name().name());
            }
            throw new ConnectorLinkPartnerException("No enabled backend found for the API key");
        }

        return linkPartner;
    }

    private static String sha256Hex(String value) {
        try {
            var digest = MessageDigest.getInstance("SHA-256")
                                      .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is not available", e);
        }
    }
}
