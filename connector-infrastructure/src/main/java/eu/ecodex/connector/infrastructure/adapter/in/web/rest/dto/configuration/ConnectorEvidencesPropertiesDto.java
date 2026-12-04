/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.configuration;

import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.configuration.container.KeystoreDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.configuration.container.PrivateKeyDto;
import eu.ecodex.connector.infrastructure.config.property.evidence.ConnectorEvidencesProperties;
import eu.ecodex.connector.infrastructure.config.property.evidence.EvidencesIssuerProperties;
import eu.ecodex.connector.infrastructure.config.property.evidence.EvidencesSignatureProperties;
import eu.europa.esig.dss.enumerations.DigestAlgorithm;
import eu.europa.esig.dss.enumerations.EncryptionAlgorithm;
import lombok.Builder;

/**
 * DTO for defining the evidence-related properties used in the connector. It never carries the
 * passwords of the keystore and of the private key.
 *
 * @param signature the signature of the evidences, without any password
 * @param issuer    the issuer of the evidences
 */
@Builder
public record ConnectorEvidencesPropertiesDto(
    SignatureDto signature,
    EvidencesIssuerProperties issuer
) {
    /**
     * Builds the DTO from the evidences properties.
     *
     * @param properties the evidences properties
     *
     * @return the DTO, which does not hold any password
     */
    public static ConnectorEvidencesPropertiesDto from(ConnectorEvidencesProperties properties) {
        return new ConnectorEvidencesPropertiesDto(
            SignatureDto.from(properties.getSignature()),
            properties.getIssuer()
        );
    }

    /**
     * The signature of the evidences: the algorithms, and the location of the keystore and of the
     * private key.
     *
     * @param encryptionAlgorithm the encryption algorithm
     * @param digestAlgorithm     the digest algorithm
     * @param keystore            the path and the type of the keystore
     * @param privateKey          the alias of the private key
     */
    public record SignatureDto(
        EncryptionAlgorithm encryptionAlgorithm,
        DigestAlgorithm digestAlgorithm,
        KeystoreDto keystore,
        PrivateKeyDto privateKey
    ) {
        static SignatureDto from(EvidencesSignatureProperties p) {
            return p == null ? null : new SignatureDto(
                p.getEncryptionAlgorithm(),
                p.getDigestAlgorithm(),
                KeystoreDto.from(p.getKeystore()),
                PrivateKeyDto.from(p.getPrivateKey())
            );
        }
    }
}
