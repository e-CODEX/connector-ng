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
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Default implementation of {@link ConnectorUploadAttachments}.
 */
@Slf4j
@Service
public class ConnectorUploadAttachmentsService implements ConnectorUploadAttachments {
    private final ConnectorMessageAttachmentRepository attachmentRepository;
    private final ConnectorFileStorageProvider storageProvider;
    private final TransactionTemplate transactionTemplate;

    /**
     * Creates the service.
     *
     * @param attachmentRepository the repository in which the attachments are saved
     * @param storageProvider      the storage to which the files are copied
     * @param transactionManager   the transaction manager of the transaction in which the
     *                             attachments are saved
     */
    public ConnectorUploadAttachmentsService(
        ConnectorMessageAttachmentRepository attachmentRepository,
        ConnectorFileStorageProvider storageProvider,
        PlatformTransactionManager transactionManager) {
        this.attachmentRepository = attachmentRepository;
        this.storageProvider = storageProvider;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Override
    public List<ConnectorMessageAttachment> execute(@NonNull List<FileUploadCommand> files) {
        log.info("Uploading attachments");

        var attachments = new ArrayList<ConnectorMessageAttachment>();
        var uploaded = new ArrayList<String>();

        try {
            for (var uploadCommand : files) {
                attachments.add(upload(uploadCommand, uploaded));
            }

            return transactionTemplate.execute(status -> save(attachments));
        } catch (Exception e) {
            deleteUploadedFiles(uploaded);
            throw new ConnectorMessageAttachmentException(e.getMessage());
        }
    }

    private List<ConnectorMessageAttachment> save(List<ConnectorMessageAttachment> attachments) {
        return attachments.stream().map(attachmentRepository::save).toList();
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

        // the file is registered before the upload so that a failing upload is removed too
        uploaded.add(identifier);
        this.storageProvider.save(attachmentToSave, uploadCommand.tempFileLocation());

        return attachmentToSave;
    }

    /**
     * Removes from the storage the files already uploaded when a later file fails or when the
     * attachments cannot be saved.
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
