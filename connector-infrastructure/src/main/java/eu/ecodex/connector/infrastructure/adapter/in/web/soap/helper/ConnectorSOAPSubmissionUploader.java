/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.soap.helper;

import eu.ecodex.connector.application.port.api.attachment.ConnectorUploadAttachments;
import eu.ecodex.connector.application.port.api.attachment.FileUploadCommand;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorMessageAttachment;
import eu.ecodex.connector.domain.transition.DomibusConnectorDetachedSignatureType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageAttachmentType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageContentType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageDocumentType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageType;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.exception.ConnectorInternalServerException;
import eu.ecodex.connector.infrastructure.adapter.out.security.container.ConnectorContainerFileNames;
import eu.europa.esig.dss.enumerations.MimeType;
import jakarta.activation.DataHandler;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.tika.Tika;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Uploads the files of a message submitted over SOAP.
 *
 * <p>The files of the request (attachments, business document, detached signature and XML
 * content) are written to temp files and registered together in one call, so that either all of
 * them are saved or none. The temp files are deleted whatever the outcome.
 */
@Component
public class ConnectorSOAPSubmissionUploader {
    private static final String DEFAULT_BUSINESS_CONTENT_NAME = "businessContent.xml";
    // the name of the file which CXF generates for the content of an attachment part
    private static final String GENERATED_FILE_SUFFIX = "default.tmp";

    private final ConnectorUploadAttachments uploadAttachments;
    private final ConnectorSOAPMessageAttachmentHelpers attachmentHelpers;
    private final Tika tika = new Tika();

    /**
     * Creates the uploader.
     *
     * @param uploadAttachments the use case that registers the files of a message (must not be
     *                          null)
     * @param attachmentHelpers the helpers that write the content of the request to temp files
     *                          (must not be null)
     */
    public ConnectorSOAPSubmissionUploader(
        ConnectorUploadAttachments uploadAttachments,
        ConnectorSOAPMessageAttachmentHelpers attachmentHelpers) {
        this.uploadAttachments = uploadAttachments;
        this.attachmentHelpers = attachmentHelpers;
    }

    /**
     * Gives the file name of the business content. The XML content of the request has no name of
     * its own: the name of its source is used when it is a usable one, and not the name of a file
     * which the web service generated.
     */
    static String businessContentFileName(String sourceName) {
        if (!StringUtils.hasText(sourceName)) {
            return DEFAULT_BUSINESS_CONTENT_NAME;
        }

        var name = StringUtils.getFilename(StringUtils.cleanPath(sourceName));

        if (name.endsWith(GENERATED_FILE_SUFFIX)
            || ConnectorContainerFileNames.violationOf(name).isPresent()) {
            return DEFAULT_BUSINESS_CONTENT_NAME;
        }

        return name;
    }

    /**
     * Uploads all the files of the message in one call, so that they are saved together: either all
     * of them are registered, or none. The temp files are deleted whatever the outcome.
     *
     * @param request the submitted message, which has been checked for completeness
     *
     * @return the identifiers of the uploaded files
     */
    public UploadedFiles upload(DomibusConnectorMessageType request) {
        var commands = new ArrayList<FileUploadCommand>();

        try {
            var attachmentCommands = toFileUploadCommands(request.getMessageAttachments());
            commands.addAll(attachmentCommands);

            var businessContent = request.getMessageContent();
            var document = businessContent.getDocument();
            var detachedSignature = document != null ? document.getDetachedSignature() : null;

            if (document != null) {
                commands.add(toFileUploadCommand(document));
            }

            if (detachedSignature != null) {
                commands.add(toFileUploadCommand(detachedSignature));
            }

            commands.add(toFileUploadCommand(businessContent));

            var identifiers = uploadAttachments
                .execute(commands)
                .stream()
                .map(ConnectorMessageAttachment::identifier)
                .toList();

            var next = attachmentCommands.size();
            var documentIdentifier = document != null ? identifiers.get(next++) : null;
            var signatureIdentifier = detachedSignature != null ? identifiers.get(next++) : null;

            return new UploadedFiles(
                identifiers.subList(0, attachmentCommands.size()),
                identifiers.get(next),
                documentIdentifier,
                signatureIdentifier
            );
        } finally {
            commands.forEach(FileUploadCommand::cleanup);
        }
    }

    private FileUploadCommand toFileUploadCommand(
        DomibusConnectorMessageDocumentType pdfBusinessContent) {
        Path tempFile = null;

        try {
            tempFile = attachmentHelpers.dataHandlerToTempFile(pdfBusinessContent.getDocument());
            var file = tempFile.toFile();
            var contentType = getContentType(tempFile, pdfBusinessContent.getDocument());

            return FileUploadCommand
                .builder()
                .filename(StringUtils.cleanPath(pdfBusinessContent.getDocumentName()))
                .contentType(contentType)
                .size(file.length())
                .tempFileLocation(tempFile)
                .description("Registered business document")
                .build();
        } catch (Exception e) {
            deleteQuietly(tempFile, e);
            throw new ConnectorInternalServerException("Unable to read the business document", e);
        }
    }

    private FileUploadCommand toFileUploadCommand(
        DomibusConnectorDetachedSignatureType detachedSignature) {
        Path tempFile = null;

        try {
            var contentType = MimeType.fromMimeTypeString(
                detachedSignature.getMimeType().toString()
            ).getMimeTypeString();

            tempFile = attachmentHelpers.bytesToTempFile(
                detachedSignature.getDetachedSignature(),
                detachedSignature.getDetachedSignatureName()
            );
            var file = tempFile.toFile();

            return FileUploadCommand
                .builder()
                .filename(StringUtils.cleanPath(detachedSignature.getDetachedSignatureName()))
                .contentType(contentType)
                .size(file.length())
                .tempFileLocation(tempFile)
                .description("Business document detached signature")
                .build();
        } catch (Exception e) {
            deleteQuietly(tempFile, e);
            throw new ConnectorInternalServerException(
                "Unable to read the business document detached signature", e);
        }
    }

    private FileUploadCommand toFileUploadCommand(
        DomibusConnectorMessageContentType businessContent) {
        Path tempFile = null;

        try {
            var xmlContent = businessContent.getXmlContent();
            tempFile = attachmentHelpers.sourceToTempFile(xmlContent);
            var filename = businessContentFileName(
                ConnectorSOAPMessageAttachmentHelpers.getSourceFileName(xmlContent)
            );
            var file = tempFile.toFile();

            return FileUploadCommand
                .builder()
                .filename(filename)
                .contentType(MediaType.APPLICATION_XML_VALUE)
                .size(file.length())
                .tempFileLocation(tempFile)
                .description("Registered business content")
                .build();
        } catch (Exception e) {
            deleteQuietly(tempFile, e);
            throw new ConnectorInternalServerException("Unable to read the business content", e);
        }
    }

    /**
     * Writes each attachment to a temp file. When one of them cannot be read, the files of the
     * previous ones are deleted: the caller only cleans up the commands it received.
     */
    private List<FileUploadCommand> toFileUploadCommands(
        List<DomibusConnectorMessageAttachmentType> attachments) {
        var commands = new ArrayList<FileUploadCommand>();

        try {
            for (var attachment : attachments) {
                commands.add(toAttachmentUploadCommand(attachment));
            }
        } catch (RuntimeException e) {
            commands.forEach(FileUploadCommand::cleanup);
            throw e;
        }

        return commands;
    }

    private FileUploadCommand toAttachmentUploadCommand(
        DomibusConnectorMessageAttachmentType attachment) {
        Path tempFile = null;

        try {
            tempFile = attachmentHelpers.dataHandlerToTempFile(attachment.getAttachment());

            return FileUploadCommand
                .builder()
                .filename(StringUtils.cleanPath(attachment.getName()))
                .contentType(attachment.getMimeType())
                .size(tempFile.toFile().length())
                .tempFileLocation(tempFile)
                .description("Registered attachment")
                .build();
        } catch (Exception e) {
            deleteQuietly(tempFile, e);
            throw new ConnectorInternalServerException("Unable to read the attachment", e);
        }
    }

    /**
     * Deletes a temp file whose upload command could not be built. A file which cannot be deleted
     * is added to the suppressed exceptions to the failure, which it must not hide.
     */
    private void deleteQuietly(Path tempFile, Exception failure) {
        if (tempFile == null) {
            return;
        }

        try {
            Files.deleteIfExists(tempFile);
        } catch (IOException e) {
            failure.addSuppressed(e);
        }
    }

    /**
     * Resolves the content type of the business document, which has no field of its own for it in
     * the request. The content is the authority: it cannot be wrong. When it does not tell, the
     * type the backend declared for the attachment part is used, if it is a specific one.
     */
    private String getContentType(Path tempFile, DataHandler declared) throws IOException {
        var detected = tika.detect(tempFile);

        if (StringUtils.hasText(detected)
            && !MediaType.APPLICATION_OCTET_STREAM_VALUE.equals(detected)) {
            return detected;
        }

        var declaredType = declared == null ? null : declared.getContentType();
        if (StringUtils.hasText(declaredType)) {
            var type = declaredType.split(";")[0].trim().toLowerCase(Locale.ROOT);

            if (!type.isEmpty() && !MediaType.APPLICATION_OCTET_STREAM_VALUE.equals(type)) {
                return type;
            }
        }

        return MediaType.APPLICATION_OCTET_STREAM_VALUE;
    }

    /**
     * The identifiers of the files of a submitted message, once uploaded.
     *
     * @param attachments       the identifiers of the attachments
     * @param businessContent   the identifier of the business content (XML)
     * @param businessDocument  the identifier of the business document, or {@code null} if the
     *                          message has none
     * @param detachedSignature the identifier of the detached signature, or {@code null} if the
     *                          document has none
     */
    public record UploadedFiles(
        List<String> attachments,
        String businessContent,
        String businessDocument,
        String detachedSignature
    ) {
    }
}
