/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.security.container;

/**
 * Provides definitions for various file paths and names used in a connector container.
 */
public interface ConnectorContainerFileDefinitions {
    /**
     * The name of the signed content ZIP.
     */
    FileDef SIGNED_CONTENT = new FileDef(null, "SignedContent.zip");
    String SIGNED_CONTENT_REF = SIGNED_CONTENT.reference();
    /**
     * The name of the PDF TrustOkToken, inside the inner ZIP.
     */
    FileDef TOKEN_PDF = new FileDef(null, "TrustOkToken.pdf");
    String TOKEN_PDF_REF = TOKEN_PDF.reference();
    /**
     * The name of the XML TrustOkToken.
     */
    FileDef TOKEN_XML = new FileDef("META-INF", "trustOkToken.xml");
    String TOKEN_XML_REF = TOKEN_XML.reference();
    /**
     * The path of the XML signatures, inside the ZIP.
     */
    FileDef SIGNATURES = new FileDef("META-INF", "signatures.xml");
    String SIGNATURES_REF = SIGNATURES.reference();
    /**
     * The name of the Asic container.
     */
    FileDef SIGNED_CONTENT_ASIC = new FileDef(null, "SignedContent.zip.ASIC");
    String SIGNED_CONTENT_ASIC_REF = SIGNED_CONTENT_ASIC.reference();

    /**
     * The name of the attachment holding the ASiC-S container of a message.
     */
    String ASICS_ATTACHMENT_NAME = "container-signed-xades-baseline-b.scs";
    /**
     * The content type of the ASiC-S container.
     */
    String ASICS_CONTENT_TYPE = "application/vnd.etsi.asic-s+zip";
    /**
     * The name of the attachment holding the XML trust token of a message.
     */
    String XML_TOKEN_ATTACHMENT_NAME = "Token.xml";
    /**
     * The name of the attachment holding the PDF trust token of a received message: the name the
     * 6.x connector gave it.
     */
    String PDF_TOKEN_ATTACHMENT_NAME = "Token.pdf";
    /**
     * The name of the business document in the container when it has none.
     */
    String DEFAULT_BUSINESS_DOCUMENT_NAME = "businessdocument";
    /**
     * The name of the detached signature in the container when it has none.
     */
    String DEFAULT_DETACHED_SIGNATURE_NAME = "detachedSignature";
    /**
     * The name of the main document of a message without business document: its XML content.
     */
    String XML_MAIN_DOCUMENT_NAME = "mainDocument.xml";

    /**
     * Represents the definition of a file with its location and name. Provides functionality to
     * normalize input and generate a complete reference combining the location and name.
     */
    record FileDef(String location, String name) {
        public FileDef {
            location = clean(location);
            name = clean(name);
        }

        private static String clean(String s) {
            if (s == null) {
                return "";
            }
            return s.strip().replaceAll("^/+|/+$", "");
        }

        public String reference() {
            var ref = location.isEmpty() ? "" : location + "/";
            return ref + name;
        }
    }
}
