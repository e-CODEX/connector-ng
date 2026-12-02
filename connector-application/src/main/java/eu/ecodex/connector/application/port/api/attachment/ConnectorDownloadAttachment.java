/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.api.attachment;

import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentDeletedException;
import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentException;
import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentNotFoundException;
import jakarta.annotation.Nonnull;

/**
 * Use case for downloading the content of a connector message attachment.
 */
public interface ConnectorDownloadAttachment {
    /**
     * Downloads the content of the attachment identified by the given identifier.
     *
     * @param identifier unique identifier of the attachment to download (must not be null)
     *
     * @return the raw content of the attachment as a byte array
     *
     * @throws ConnectorMessageAttachmentNotFoundException if the attachment does not exist
     * @throws ConnectorMessageAttachmentDeletedException if the attachment was deleted and its
     *     content is no longer available
     * @throws ConnectorMessageAttachmentException if the content of the attachment is missing from
     *     the storage
     */
    byte[] execute(@Nonnull String identifier);
}
