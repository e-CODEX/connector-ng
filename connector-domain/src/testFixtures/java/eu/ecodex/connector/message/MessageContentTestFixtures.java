/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.message;

import eu.ecodex.connector.domain.model.message.content.ConnectorMessageBusinessContent;

/**
 * Builds the business content of the fixture messages.
 */
public final class MessageContentTestFixtures {
    private MessageContentTestFixtures() {
    }

    public static ConnectorMessageBusinessContent createContent() {
        return ConnectorMessageBusinessContent
            .builder()
            .xmlContent(MessageAttachmentTestFixtures.createBusinessContentAttachment())
            .businessDocument(
                ConnectorMessageDocumentTestFixtures.createSignatureBasedDocument())
            .build();
    }
}
