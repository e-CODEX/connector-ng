/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.parser;

import eu.ecodex.connector.application.port.api.attachment.ConnectorUploadAttachments;
import eu.ecodex.connector.application.port.api.attachment.FileUploadCommand;
import eu.ecodex.connector.domain.model.businessdomain.ConnectorBusinessDomain;
import eu.ecodex.connector.domain.model.businessdomain.ConnectorBusinessDomainIdentifier;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorMessageAttachment;
import eu.ecodex.connector.domain.model.message.content.ConnectorMessageBusinessContent;
import eu.ecodex.connector.domain.model.message.content.ConnectorMessageBusinessDocument;
import eu.ecodex.connector.domain.model.pmode.ConnectorPartyRoleType;
import eu.ecodex.connector.domain.model.pmode.ConnectorProcessingModeParty;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.exception.ConnectorAttachmentUploadException;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.message.outbound.ConnectorOutboundMessageBusinessContent;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.message.outbound.ConnectorOutboundMessageBusinessDocument;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.message.outbound.ConnectorOutboundMessageDetachedSignature;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.message.outbound.ConnectorOutboundMessageParty;
import eu.ecodex.connector.infrastructure.helper.ConnectorTempFilesHelper;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/**
 * Parses outbound message data received through the REST API and converts it into connector domain
 * objects.
 */
@Component
public class ConnectorRestOutboundMessageParser {
    private final ConnectorUploadAttachments uploadAttachmentsService;
    private final ConnectorTempFilesHelper tempFilesHelper;

    public ConnectorRestOutboundMessageParser(
        ConnectorUploadAttachments uploadAttachmentsService,
        ConnectorTempFilesHelper tempFilesHelper) {
        this.uploadAttachmentsService = uploadAttachmentsService;
        this.tempFilesHelper = tempFilesHelper;
    }

    /**
     * Resolves a business domain identifier from the provided message lane identifier.
     *
     * <p>If the identifier is {@code null}, the default business domain identifier
     * is returned.</p>
     *
     * @param identifier the message lane identifier, or {@code null} to use the default
     *
     * @return the resolved business domain identifier
     */
    public ConnectorBusinessDomainIdentifier resolveBusinessDomainIdentifier(String identifier) {
        if (identifier == null) {
            return ConnectorBusinessDomain.DEFAULT_BUSINESS_DOMAIN_ID;
        }

        return ConnectorBusinessDomainIdentifier
            .builder()
            .messageLaneIdentifier(identifier)
            .build();
    }

    /**
     * Converts business content into connector message business content.
     *
     * <p>All the files of the content are uploaded in one call, so that they are saved together:
     * either all of them are registered, or none.
     *
     * @param businessContent the representation of the business content
     *
     * @return the corresponding connector message business content
     *
     * @throws IOException                        if a temporary file cannot be created
     * @throws ConnectorAttachmentUploadException if the attachments cannot be uploaded
     */
    public ConnectorMessageBusinessContent toBusinessContent(
        ConnectorOutboundMessageBusinessContent businessContent) throws IOException {
        var businessDocumentRequest = businessContent.businessDocument();
        var signatureFile = signatureOf(businessDocumentRequest);

        // the business document is optional: without it, the XML content is the main document
        var parts = new ArrayList<UploadPart>();
        if (businessDocumentRequest != null) {
            parts.add(new UploadPart(businessDocumentRequest.document(), "Business document"));
        }

        if (signatureFile != null) {
            parts.add(
                new UploadPart(signatureFile, "Business document detached signature"));
        }

        parts.add(new UploadPart(businessContent.xmlContent(), "Business content"));

        var uploaded = upload(parts).iterator();
        var businessDocument = businessDocumentRequest == null
            ? null
            : ConnectorMessageBusinessDocument
              .builder()
              .content(uploaded.next())
              .detachedSignature(signatureFile == null ? null : uploaded.next())
              .aesType(businessDocumentRequest.aesType())
              .build();

        return ConnectorMessageBusinessContent
            .builder()
            .xmlContent(uploaded.next())
            .businessDocument(businessDocument)
            .build();
    }

    private static MultipartFile signatureOf(
        ConnectorOutboundMessageBusinessDocument businessDocument) {
        if (businessDocument == null) {
            return null;
        }

        ConnectorOutboundMessageDetachedSignature detachedSignature =
            businessDocument.detachedSignature();

        return detachedSignature == null ? null : detachedSignature.signature();
    }

    /**
     * Uploads a multipart file and converts it into a connector message attachment.
     *
     * @param file        the multipart file to upload
     * @param description the attachment description
     *
     * @return the resulting connector message attachment
     *
     * @throws IOException                        if the temporary file cannot be created or
     *                                            deleted
     * @throws ConnectorAttachmentUploadException if the attachment upload fails
     */
    public ConnectorMessageAttachment toAttachment(MultipartFile file, String description)
        throws IOException {
        return upload(List.of(new UploadPart(file, description))).getFirst();
    }

    /**
     * Writes the files to temp files and registers them in one call. The temp files are deleted
     * whatever the outcome, including those written before another one failed.
     */
    private List<ConnectorMessageAttachment> upload(List<UploadPart> parts) throws IOException {
        var commands = new ArrayList<FileUploadCommand>();

        try {
            for (var part : parts) {
                commands.add(toUploadCommand(part));
            }

            try {
                return uploadAttachmentsService.execute(commands);
            } catch (RuntimeException e) {
                throw new ConnectorAttachmentUploadException(
                    "Failed to upload attachment: " + namesOf(parts), e);
            }
        } finally {
            commands.forEach(FileUploadCommand::cleanup);
        }
    }

    private FileUploadCommand toUploadCommand(UploadPart part) throws IOException {
        var file = part.file();
        var filename = StringUtils.cleanPath(Objects.requireNonNull(file.getOriginalFilename()));
        var tempLocation = tempFilesHelper.create("upload-", filename);

        try {
            file.transferTo(tempLocation);

            return FileUploadCommand
                .builder()
                .contentType(Objects.requireNonNull(file.getContentType()))
                .filename(filename)
                .tempFileLocation(tempLocation)
                .size(file.getSize())
                .description(part.description())
                .build();
        } catch (Exception e) {
            Files.deleteIfExists(tempLocation);
            throw new ConnectorAttachmentUploadException(
                "Failed to upload attachment: " + file.getName(), e);
        }
    }

    private static String namesOf(List<UploadPart> parts) {
        return parts.stream()
                    .map(part -> part.file().getName())
                    .collect(Collectors.joining(", "));
    }

    private ConnectorMessageAttachment toAttachmentReference(String identifier) {
        return ConnectorMessageAttachment
            .builder()
            .identifier(identifier)
            .build();
    }

    /**
     * Converts a list of attachment identifiers into connector message attachments.
     *
     * @param identifiers the attachment identifiers, or {@code null}
     *
     * @return the corresponding attachments, or an empty list if the identifiers are {@code null}
     */
    public List<ConnectorMessageAttachment> toAttachments(List<String> identifiers) {
        if (identifiers == null) {
            return new ArrayList<>();
        }

        return identifiers.stream()
                          .map(this::toAttachmentReference)
                          .toList();
    }

    /**
     * Converts a message party into a connector party.
     *
     * @param party    the representation of the party
     * @param roleType the connector role type assigned to the party
     *
     * @return the corresponding connector party
     */
    public ConnectorProcessingModeParty toParty(
        ConnectorOutboundMessageParty party,
        ConnectorPartyRoleType roleType) {
        return ConnectorProcessingModeParty
            .builder()
            .identifier(party.identifier())
            .identifierType(party.identifierType())
            .role(party.role())
            .roleType(roleType)
            .build();
    }

    private record UploadPart(MultipartFile file, String description) {
    }
}
