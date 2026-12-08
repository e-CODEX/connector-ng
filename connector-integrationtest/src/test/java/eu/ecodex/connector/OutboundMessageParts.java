/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector;

import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;

/**
 * The multipart body of a request which submits an outbound message to the REST API.
 */
public final class OutboundMessageParts {
    private OutboundMessageParts() {
    }

    /**
     * Builds the parts of a valid outbound message of the default business domain and of the
     * {@code Connector-TEST} service.
     *
     * @param attachmentIds         the identifiers of the uploaded attachments, or {@code null}
     * @param withDetachedSignature whether the business document has a detached signature
     *
     * @return the parts to send as the body of the request
     */
    public static LinkedMultiValueMap<String, Object> build(
        List<String> attachmentIds,
        boolean withDetachedSignature
    ) {
        var parts = new LinkedMultiValueMap<String, Object>();

        parts.add("businessDomainIdentifier", "default_business_domain");
        parts.add(
            "backendMessageIdentifier",
            "56ed1a8f-b089-4615-9ddd-da302a665a11@backend_system"
        );

        parts.add(
            "businessContent.xmlContent",
            FilePartTestFixtures.filePart(
                "Form_A.xml",
                FileTestFixtures.readAsBytes("raw/Form_A.xml"),
                MediaType.APPLICATION_XML
            )
        );

        parts.add(
            "businessContent.businessDocument.document",
            FilePartTestFixtures.filePart(
                "test-pdf.pdf",
                FileTestFixtures.readAsBytes("raw/test-pdf.pdf"),
                MediaType.APPLICATION_PDF
            )
        );

        parts.add(
            "businessContent.businessDocument.aesType",
            "SIGNATURE_BASED"
        );

        // detached signature (optional)
        if (withDetachedSignature) {
            parts.add(
                "businessContent.businessDocument.detachedSignature.signature",
                FilePartTestFixtures.filePart(
                    "DetachedNonSigned.xml",
                    FileTestFixtures.readAsBytes("raw/signature/DetachedNonSigned.xml"),
                    MediaType.APPLICATION_XML
                )
            );
            parts.add(
                "businessContent.businessDocument.detachedSignature.mimeType",
                "XML"
            );
        }

        // AS4 properties
        parts.add(
            "as4Properties.conversationIdentifier",
            "e6a173ec-de21-46dc-8a19-63a6cb74915d"
        );
        parts.add("as4Properties.originalSender", "alice");
        parts.add("as4Properties.finalRecipient", "bob");
        parts.add("as4Properties.service.name", "Connector-TEST");
        parts.add("as4Properties.service.type", "urn:e-codex:services:");
        parts.add("as4Properties.action.name", "ConTest_Form");
        parts.add("as4Properties.fromParty.identifier", "BL");
        parts.add(
            "as4Properties.fromParty.identifierType",
            "urn:oasis:names:tc:ebcore:partyid-type:ecodex"
        );
        parts.add("as4Properties.fromParty.role", "GW");
        parts.add("as4Properties.toParty.identifier", "RE");
        parts.add(
            "as4Properties.toParty.identifierType",
            "urn:oasis:names:tc:ebcore:partyid-type:ecodex"
        );
        parts.add("as4Properties.toParty.role", "GW");

        // optional attachments list
        if (attachmentIds != null) {
            attachmentIds.forEach(id -> parts.add("attachments", id));
        }

        return parts;
    }

    /**
     * Removes the business document, and its detached signature, from the parts of a message: the
     * XML content is then its main document.
     *
     * @param parts the parts built by {@link #build}
     *
     * @return the same parts, without the business document
     */
    public static LinkedMultiValueMap<String, Object> withoutBusinessDocument(
        LinkedMultiValueMap<String, Object> parts) {
        parts.keySet().removeIf(name -> name.startsWith("businessContent.businessDocument"));

        return parts;
    }
}
