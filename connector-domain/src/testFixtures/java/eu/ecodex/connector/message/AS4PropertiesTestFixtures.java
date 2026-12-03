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

import eu.ecodex.connector.domain.model.message.ConnectorMessageAS4Properties;
import eu.ecodex.connector.pmode.ActionTestFixtures;
import eu.ecodex.connector.pmode.PartyTestFixtures;
import eu.ecodex.connector.pmode.ServiceTestFixtures;

/**
 * Builds the AS4 properties of the fixture messages.
 */
public final class AS4PropertiesTestFixtures {
    public static final String CONVERSATION_IDENTIFIER = "e6a173ec-de21-46dc-8a19-63a6cb74915d";
    public static final String ORIGINAL_SENDER = "alice";
    public static final String FINAL_RECIPIENT = "bob";

    private AS4PropertiesTestFixtures() {
    }

    public static ConnectorMessageAS4Properties.ConnectorMessageAS4PropertiesBuilder
        defaultAS4Properties() {
        return ConnectorMessageAS4Properties
            .builder()
            .conversationIdentifier(CONVERSATION_IDENTIFIER)
            .ebmsMessageIdentifier(null)
            .originalSender(ORIGINAL_SENDER)
            .finalRecipient(FINAL_RECIPIENT)
            .fromParty(PartyTestFixtures.createFromParty())
            .toParty(PartyTestFixtures.createToParty())
            .service(ServiceTestFixtures.createService())
            .action(ActionTestFixtures.createAction());
    }
}
