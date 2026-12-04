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

import eu.ecodex.connector.infrastructure.config.property.businessdomain.ConnectorBusinessDomainProperties;
import eu.ecodex.connector.infrastructure.config.property.businessdomain.DefaultBusinessDomainPmodeProperties;
import eu.ecodex.connector.infrastructure.config.property.businessdomain.DefaultBusinessDomainProperties;
import java.util.List;
import lombok.Builder;

/**
 * DTO for the connector business domain configuration. It never carries the password of the
 * truststore of a processing mode.
 *
 * @param defaults the business domains created at startup, without any password
 */
@Builder
public record ConnectorBusinessDomainPropertiesDto(
    List<DefaultBusinessDomainDto> defaults
) {
    /**
     * Builds the DTO from the business domain properties.
     *
     * @param properties the business domain properties
     *
     * @return the DTO, which does not hold any password
     */
    public static ConnectorBusinessDomainPropertiesDto from(
        ConnectorBusinessDomainProperties properties) {
        var defaults = properties.getDefaults();
        return new ConnectorBusinessDomainPropertiesDto(
            defaults == null ? null : defaults.stream().map(DefaultBusinessDomainDto::from).toList()
        );
    }

    /**
     * A business domain created at startup.
     *
     * @param identifier  the identifier of the business domain
     * @param description the description of the business domain
     * @param enabled     whether the business domain is enabled
     * @param pmode       the files of its processing mode
     */
    public record DefaultBusinessDomainDto(
        String identifier,
        String description,
        boolean enabled,
        PmodeDto pmode
    ) {
        static DefaultBusinessDomainDto from(DefaultBusinessDomainProperties p) {
            return new DefaultBusinessDomainDto(
                p.getIdentifier(),
                p.getDescription(),
                p.isEnabled(),
                PmodeDto.from(p.getPmode())
            );
        }
    }

    /**
     * The files of the processing mode of a business domain.
     *
     * @param file       the processing mode file
     * @param truststore the truststore file
     */
    public record PmodeDto(String file, String truststore) {
        static PmodeDto from(DefaultBusinessDomainPmodeProperties p) {
            return p == null ? null : new PmodeDto(p.getFile(), p.getTruststore());
        }
    }
}
