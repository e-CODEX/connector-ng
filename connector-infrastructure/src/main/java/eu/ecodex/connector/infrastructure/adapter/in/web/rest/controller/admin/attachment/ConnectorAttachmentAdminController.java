/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.admin.attachment;

import eu.ecodex.connector.application.port.api.attachment.ConnectorDownloadAttachment;
import eu.ecodex.connector.application.port.api.attachment.ConnectorListAttachments;
import eu.ecodex.connector.application.port.api.attachment.ConnectorRetrieveAttachment;
import eu.ecodex.connector.application.port.query.filter.ConnectorAttachmentsListFilter;
import eu.ecodex.connector.application.port.query.filter.ConnectorDateRangeFilter;
import eu.ecodex.connector.application.port.query.paging.ConnectorPageRequest;
import eu.ecodex.connector.application.port.query.paging.ConnectorPageResult;
import eu.ecodex.connector.application.port.query.paging.ConnectorSortDirection;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorAttachmentStorage;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorAttachmentType;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.ConnectorAttachmentDto;
import eu.ecodex.connector.infrastructure.helper.ConnectorDownloadHeaders;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

/**
 * Defines the REST controller for managing large files within the connector system.
 */
@RestController
public class ConnectorAttachmentAdminController implements ConnectorAttachmentAdminApi {
    private final ConnectorListAttachments listAttachments;
    private final ConnectorDownloadAttachment downloadAttachment;
    private final ConnectorRetrieveAttachment retrieveAttachment;

    /**
     * Constructs a new instance of the {@code ConnectorAttachmentAdminController}.
     *
     * @param listAttachments    the service responsible for listing message attachments
     * @param downloadAttachment the service used for downloading message attachments
     * @param retrieveAttachment the service used for retrieving metadata of a specific attachment
     */
    public ConnectorAttachmentAdminController(
        ConnectorListAttachments listAttachments,
        ConnectorDownloadAttachment downloadAttachment,
        ConnectorRetrieveAttachment retrieveAttachment) {
        this.listAttachments = listAttachments;
        this.downloadAttachment = downloadAttachment;
        this.retrieveAttachment = retrieveAttachment;
    }

    @Override
    public ConnectorPageResult<ConnectorAttachmentDto> listAttachments(
        int page, int size,
        String messageIdentifier,
        String name,
        List<ConnectorAttachmentType> types,
        List<ConnectorAttachmentStorage> storages,
        Instant from,
        Instant to) {
        var pageRequest = ConnectorPageRequest.of(
            page,
            size,
            "createdAt",
            ConnectorSortDirection.DESC
        );

        var filter = ConnectorAttachmentsListFilter.of(
            pageRequest,
            messageIdentifier,
            name,
            types,
            storages,
            ConnectorDateRangeFilter.of(from, to)
        );

        var attachments = listAttachments.execute(filter);

        return ConnectorPageResult.of(
            attachments.content().stream().map(ConnectorAttachmentDto::from).toList(),
            attachments.size(),
            attachments.totalElements(),
            attachments.totalPages()
        );
    }

    @Override
    public ResponseEntity<byte[]> download(String identifier) {
        var attachment = retrieveAttachment.execute(identifier);
        var document = downloadAttachment.execute(identifier);
        return ResponseEntity.ok()
                             .contentType(ConnectorDownloadHeaders.mediaType(
                                 attachment.contentType()
                             ))
                             .contentLength(document.length)
                             .header(
                                 HttpHeaders.CONTENT_DISPOSITION,
                                 ConnectorDownloadHeaders.attachment(attachment.name())
                             )
                             .body(document);
    }
}
