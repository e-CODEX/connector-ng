/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter;

import eu.ecodex.connector.application.port.spi.ConnectorBusinessDomainRepository;
import eu.ecodex.connector.domain.model.businessdomain.ConnectorBusinessDomain;
import eu.ecodex.connector.domain.model.businessdomain.ConnectorBusinessDomainIdentifier;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.ConnectorBusinessDomainEntity;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.repository.ConnectorBusinessDomainJpaRepository;
import java.util.List;
import lombok.NonNull;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

/**
 * Default implementation of {@link ConnectorBusinessDomainRepository}.
 */
@Component
public class ConnectorDBBusinessDomainRepository implements ConnectorBusinessDomainRepository {
    private final ConnectorBusinessDomainJpaRepository businessDomainJpaRepository;

    /**
     * Constructs a new instance of {@code ConnectorBusinessDomainRepositoryImpl} with the provided
     * JPA repository.
     *
     * @param businessDomainJpaRepository the repository used for accessing and managing
     *                                    {@link ConnectorBusinessDomainEntity} entities in the
     *                                    database; must not be null.
     */
    public ConnectorDBBusinessDomainRepository(
        ConnectorBusinessDomainJpaRepository businessDomainJpaRepository) {
        this.businessDomainJpaRepository = businessDomainJpaRepository;
    }

    /**
     * Converts a {@link ConnectorBusinessDomainEntity} to its corresponding
     * {@link ConnectorBusinessDomain} representation.
     *
     * @param entity the {@link ConnectorBusinessDomainEntity} object to be converted; may be null.
     *
     * @return the converted {@link ConnectorBusinessDomain} object, or null if the input entity is
     *     null.
     */
    public static ConnectorBusinessDomain toDomain(ConnectorBusinessDomainEntity entity) {
        if (entity == null) {
            return null;
        }

        return ConnectorBusinessDomain
            .builder()
            .uuid(entity.getUuid())
            .description(entity.getDescription())
            .enabled(entity.isEnabled())
            .identifier(
                ConnectorBusinessDomainIdentifier
                    .builder()
                    .messageLaneIdentifier(entity.getIdentifier()).build()
            )
            .source(entity.getSource())
            .createdAt(entity.getCreatedAt())
            .updatedAt(entity.getUpdatedAt())
            .build();
    }

    /**
     * Converts a {@link ConnectorBusinessDomain} object into a
     * {@link ConnectorBusinessDomainEntity} object to be used for persistence.
     *
     * @param businessDomain the {@link ConnectorBusinessDomain} object to be converted; must not be
     *                       null.
     *
     * @return the corresponding {@link ConnectorBusinessDomainEntity} instance constructed from the
     *     {@link ConnectorBusinessDomain}.
     */
    public static ConnectorBusinessDomainEntity toEntity(ConnectorBusinessDomain businessDomain) {
        return ConnectorBusinessDomainEntity
            .builder()
            .identifier(businessDomain.identifier().messageLaneIdentifier())
            .enabled(businessDomain.enabled())
            .description(businessDomain.description())
            .source(businessDomain.source())
            .build();
    }

    @Override
    public ConnectorBusinessDomain save(@NonNull ConnectorBusinessDomain businessDomain) {

        var savedEntity = businessDomainJpaRepository.save(toEntity(businessDomain));

        return toDomain(savedEntity);
    }

    @Override
    public ConnectorBusinessDomain findByIdentifier(
        @NonNull ConnectorBusinessDomainIdentifier identifier) {
        var entity = businessDomainJpaRepository.findByIdentifier(
            identifier.messageLaneIdentifier()
        );

        return toDomain(entity);
    }

    @Override
    public List<ConnectorBusinessDomain> findAll() {
        var businessDomains = businessDomainJpaRepository.findAll(
            Sort.by(Sort.Order.asc("identifier"))
        );

        return businessDomains.stream()
                              .map(ConnectorDBBusinessDomainRepository::toDomain)
                              .toList();
    }
}
