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

import eu.ecodex.connector.domain.transition.DomibusConnectorMessageDocumentType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageType;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.exception.ConnectorBadRequestException;
import eu.ecodex.connector.infrastructure.adapter.out.security.container.ConnectorContainerFileNames;
import lombok.experimental.UtilityClass;
import org.springframework.util.StringUtils;

/**
 * Checks that a message submitted by a backend is complete, before anything is saved, so that the
 * backend is told what is missing instead of getting a generic failure.
 *
 * <p>Every message of the {@link ConnectorBadRequestException} thrown here is written for the
 * backend, and is returned to it.
 */
@UtilityClass
public class ConnectorSOAPMessageRequestChecker {
    /**
     * Checks the parts every submission needs: the request and its message details.
     *
     * @param request the submitted message
     *
     * @throws ConnectorBadRequestException if the request or its details are missing
     */
    public static void checkRequest(DomibusConnectorMessageType request) {
        if (request == null) {
            throw new ConnectorBadRequestException("The request is empty");
        }

        if (request.getMessageDetails() == null) {
            throw new ConnectorBadRequestException("The message has no message details");
        }
    }

    /**
     * Checks a business message: its details, its content, its business document, if it has one,
     * and the names of its files.
     *
     * @param request the submitted business message, which {@link #checkRequest} accepted
     *
     * @throws ConnectorBadRequestException if a part is missing or a file name cannot be used
     */
    public static void checkBusinessMessage(DomibusConnectorMessageType request) {
        checkDetails(request);

        var content = request.getMessageContent();

        if (content == null) {
            throw new ConnectorBadRequestException("The message has no message content");
        }

        if (content.getXmlContent() == null) {
            throw new ConnectorBadRequestException("The message has no business content");
        }

        // the business document is optional: without it, the XML content is the main document
        var document = content.getDocument();

        if (document != null) {
            checkBusinessDocument(document);
        }

        for (var attachment : request.getMessageAttachments()) {
            checkFileName("attachment", attachment.getName());

            if (attachment.getAttachment() == null) {
                throw new ConnectorBadRequestException(
                    "The attachment [%s] has no content".formatted(attachment.getName()));
            }

            if (!StringUtils.hasText(attachment.getMimeType())) {
                throw new ConnectorBadRequestException(
                    "The attachment [%s] has no mime type".formatted(attachment.getName()));
            }
        }
    }

    private static void checkBusinessDocument(DomibusConnectorMessageDocumentType document) {
        if (document.getDocument() == null) {
            throw new ConnectorBadRequestException(
                document.getAesType() == null
                    ? "The business document has no content"
                    : "The aesType [%s] needs a business document, which has no content"
                        .formatted(document.getAesType().value())
            );
        }

        checkFileName("business document", document.getDocumentName());

        var signature = document.getDetachedSignature();

        if (signature != null) {
            if (signature.getDetachedSignature() == null) {
                throw new ConnectorBadRequestException("The detached signature has no content");
            }

            if (signature.getMimeType() == null) {
                throw new ConnectorBadRequestException("The detached signature has no mime type");
            }

            checkFileName("detached signature", signature.getDetachedSignatureName());
        }
    }

    private static void checkDetails(DomibusConnectorMessageType request) {
        var details = request.getMessageDetails();

        if (details.getService() == null) {
            throw new ConnectorBadRequestException("The message details have no service");
        }

        if (details.getAction() == null) {
            throw new ConnectorBadRequestException("The message details have no action");
        }

        if (details.getFromParty() == null) {
            throw new ConnectorBadRequestException("The message details have no from party");
        }

        if (details.getToParty() == null) {
            throw new ConnectorBadRequestException("The message details have no to party");
        }
    }

    private static void checkFileName(String file, String name) {
        ConnectorContainerFileNames
            .violationOf(name)
            .ifPresent(violation -> {
                throw new ConnectorBadRequestException(
                    "The name [%s] of the %s cannot be used: it %s".formatted(name, file, violation)
                );
            });
    }
}
