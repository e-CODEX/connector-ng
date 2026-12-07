/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.attachment;

import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentException;
import eu.ecodex.connector.application.port.api.attachment.ConnectorUploadAttachments;
import eu.ecodex.connector.application.port.api.attachment.FileUploadCommand;
import eu.ecodex.connector.application.port.spi.ConnectorFileStorageProvider;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageAttachmentRepository;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorAttachmentType;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorMessageAttachment;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default implementation of {@link ConnectorUploadAttachments}.
 */
@Slf4j
@Service
@Transactional
public class ConnectorUploadAttachmentsService implements ConnectorUploadAttachments {
    private final ConnectorMessageAttachmentRepository attachmentRepository;
    private final ConnectorFileStorageProvider storageProvider;

    public ConnectorUploadAttachmentsService(
        ConnectorMessageAttachmentRepository attachmentRepository,
        ConnectorFileStorageProvider storageProvider) {
        this.attachmentRepository = attachmentRepository;
        this.storageProvider = storageProvider;
    }

    @Override
    public List<ConnectorMessageAttachment> execute(@NonNull List<FileUploadCommand> files) {
        log.info("Uploading attachments");

        var saved = new ArrayList<ConnectorMessageAttachment>();
        var uploaded = new ArrayList<String>();

        try {
            for (var uploadCommand : files) {
                saved.add(upload(uploadCommand, uploaded));
            }
        } catch (Exception e) {
            deleteUploadedFiles(uploaded);
            throw new ConnectorMessageAttachmentException(e.getMessage());
        }

        return List.copyOf(saved);
    }

    private ConnectorMessageAttachment upload(
        FileUploadCommand uploadCommand,
        List<String> uploaded) {
        var identifier = "%s-%s".formatted(UUID.randomUUID(), uploadCommand.filename());

        var attachmentToSave = ConnectorMessageAttachment
            .builder()
            .identifier(identifier)
            .name(uploadCommand.filename())
            .size(uploadCommand.size())
            .contentType(uploadCommand.contentType())
            .description(uploadCommand.description())
            .storage(storageProvider.getStorage())
            .type(ConnectorAttachmentType.ATTACHMENT)
            .build();

        var savedAttachment = this.attachmentRepository.save(attachmentToSave);

        // the file is registered before the upload so that a failing upload is not missed
        uploaded.add(identifier);
        this.storageProvider.save(attachmentToSave, uploadCommand.tempFileLocation());

        return savedAttachment;
    }

    /**
     * Removes from the storage the files already uploaded when a later file fails. The database
     * records are rolled back with the transaction, but the storage is not transactional: the files
     * would stay there, with no record that tells they exist.
     */
    private void deleteUploadedFiles(List<String> uploaded) {
        for (var identifier : uploaded) {
            try {
                storageProvider.deleteByIdentifier(identifier);
            } catch (RuntimeException e) {
                log.warn("Failed to remove the uploaded file [{}] from the storage", identifier, e);
            }
        }
    }
}
