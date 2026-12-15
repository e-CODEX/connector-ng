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

import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentNotFoundException;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorMessageAttachment;
import jakarta.annotation.Nonnull;

/**
 * Use case for retrieving the metadata of a connector message attachment.
 */
public interface ConnectorRetrieveAttachment {
    /**
     * Retrieves the {@link ConnectorMessageAttachment} identified by the given identifier.
     *
     * @param identifier unique identifier of the attachment to retrieve (must not be null)
     *
     * @return the {@link ConnectorMessageAttachment} associated with the given identifier
     *
     * @throws ConnectorMessageAttachmentNotFoundException if the attachment does not exist
     */
    ConnectorMessageAttachment execute(@Nonnull String identifier);

    /**
     * Retrieves the attachment identified by the given identifier, only if its message belongs to
     * the given backend: the attachment of another backend, or one not linked to a message, is
     * reported as not found.
     *
     * @param identifier  unique identifier of the attachment to retrieve (must not be null)
     * @param backendName name of the backend that must own the message of the attachment
     *
     * @return the {@link ConnectorMessageAttachment} associated with the given identifier
     *
     * @throws ConnectorMessageAttachmentNotFoundException if the backend has no such attachment
     */
    ConnectorMessageAttachment execute(@Nonnull String identifier, @Nonnull String backendName);
}
