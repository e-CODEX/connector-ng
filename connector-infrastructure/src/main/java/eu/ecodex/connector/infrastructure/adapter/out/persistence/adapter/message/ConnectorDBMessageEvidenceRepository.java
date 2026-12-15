/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.message;

import eu.ecodex.connector.application.exception.evidence.ConnectorEvidenceNotFoundException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageNotFoundException;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageEvidenceRepository;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorMessageEvidence;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.message.ConnectorMessageEntity;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.message.ConnectorMessageEvidenceEntity;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.repository.ConnectorEvidenceJpaRepository;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.repository.message.ConnectorMessageJpaRepository;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import lombok.NonNull;
import org.springframework.stereotype.Component;

/**
 * RDBMS implementation of {@link ConnectorMessageEvidenceRepository}.
 */
@Component
public class ConnectorDBMessageEvidenceRepository implements ConnectorMessageEvidenceRepository {
    private final ConnectorEvidenceJpaRepository evidenceJpaRepository;
    private final ConnectorMessageJpaRepository messageJpaRepository;

    /**
     * Constructs an instance of ConnectorMessageEvidenceRepositoryImpl with the necessary JPA
     * repositories to perform persistence operations.
     *
     * @param evidenceJpaRepository Repository for performing CRUD operations on
     *                              ConnectorMessageEvidenceEntity instances.
     * @param messageJpaRepository  Repository for performing CRUD operations on
     *                              ConnectorMessageEntity instances and finding messages by their
     *                              identifier.
     */
    public ConnectorDBMessageEvidenceRepository(
        ConnectorEvidenceJpaRepository evidenceJpaRepository,
        ConnectorMessageJpaRepository messageJpaRepository) {
        this.evidenceJpaRepository = evidenceJpaRepository;
        this.messageJpaRepository = messageJpaRepository;
    }

    static ConnectorMessageEvidence toDomain(ConnectorMessageEvidenceEntity entity) {
        if (entity == null) {
            return null;
        }

        return ConnectorMessageEvidence
            .builder()
            .uuid(entity.getUuid())
            .content(entity.getContent().getBytes())
            .type(entity.getType())
            .createdAt(entity.getCreatedAt())
            .updatedAt(entity.getUpdatedAt())
            .deliveredToLinkPartnerAt(entity.getDeliveredToLinkPartnerAt())
            .build();
    }

    @Override
    public ConnectorMessageEvidence save(
        @NonNull ConnectorMessageEvidence evidence,
        @NonNull String messageIdentifier) {
        var message = messageJpaRepository.findByIdentifier(messageIdentifier);

        if (message == null) {
            throw new ConnectorMessageNotFoundException(
                "No message found for identifier: " + messageIdentifier);
        }

        var evidenceToSave = toEntity(evidence, message);
        var savedEvidence = evidenceJpaRepository.save(evidenceToSave);

        return toDomain(savedEvidence);
    }

    @Override
    public ConnectorMessageEvidence findByUuid(@NonNull String uuid) {
        var evidence = this.evidenceJpaRepository.findByUuid(uuid);
        return toDomain(evidence);
    }

    @Override
    public ConnectorMessageEvidence findByUuidAndBackendName(
        @NonNull String uuid,
        @NonNull String backendName) {
        return toDomain(
            this.evidenceJpaRepository.findByUuidAndMessageBackendName(uuid, backendName)
        );
    }

    @Override
    public void setDeliveredToLinkPartnerAt(@NonNull String uuid) {
        var evidence = evidenceJpaRepository.findByUuid(uuid);

        if (evidence == null) {
            throw new ConnectorEvidenceNotFoundException(
                "No evidence found for uuid: " + uuid);
        }

        evidence.setDeliveredToLinkPartnerAt(Instant.now());
        evidenceJpaRepository.save(evidence);
    }

    private ConnectorMessageEvidenceEntity toEntity(
        ConnectorMessageEvidence evidence,
        ConnectorMessageEntity message) {

        if (evidence.content() == null) {
            throw new IllegalArgumentException("Evidence content may not be null");
        }

        return ConnectorMessageEvidenceEntity
            .builder()
            .content(new String(evidence.content(), StandardCharsets.UTF_8))
            .type(evidence.type())
            .message(message)
            .build();
    }
}
