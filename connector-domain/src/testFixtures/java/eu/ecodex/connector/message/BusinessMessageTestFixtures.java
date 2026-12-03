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

import eu.ecodex.connector.FixtureTimes;
import eu.ecodex.connector.businessdomain.BusinessDomainTestFixtures;
import eu.ecodex.connector.domain.ConnectorDefaults;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessageStatus;
import eu.ecodex.connector.domain.model.message.ConnectorMessageDirection;
import eu.ecodex.connector.evidence.EvidenceTestFixtures;
import eu.ecodex.connector.link.LinkPartnerTestFixtures;
import eu.ecodex.connector.pmode.PartyTestFixtures;
import java.util.List;

/**
 * Builds the business messages used by the tests: outbound, inbound,
 * confirmed, rejected, and the invalid variants the verifiers have to refuse.
 */
public final class BusinessMessageTestFixtures {
    public static final String MESSAGE_IDENTIFIER =
        "223caef9-cae9-4387-a38c-ad4879f94b4e@connector.ecodex.eu";
    public static final String BACKEND_MESSAGE_IDENTIFIER =
        "85964ab5-b04b-4d45-97d1-962b565e22df@connector.ecodex.eu";

    private BusinessMessageTestFixtures() {
    }

    public static ConnectorBusinessMessage createOutboundMessage() {
        var builder = backendToGatewayMessage();
        return builder.build();
    }

    public static ConnectorBusinessMessage createInboundMessage() {
        return backendToGatewayMessage()
            .direction(ConnectorMessageDirection.GATEWAY_TO_BACKEND)
            .attachments(List.of(
                MessageAttachmentTestFixtures.createXMLTrustOKTokenAttachment()
            ))
            .transportedEvidences(
                List.of(EvidenceTestFixtures.createRelayREMMDAcceptanceEvidence())
            ).build();
    }

    public static ConnectorBusinessMessage createValidatedInboundMessage() {
        return createInboundMessage()
            .toBuilder()
            .attachments(List.of(
                MessageAttachmentTestFixtures.createPDFTrustOKTokenAttachment(),
                MessageAttachmentTestFixtures.createXMLTrustOKTokenAttachment()
            ))
            .transportedEvidences(
                List.of(EvidenceTestFixtures.createRelayREMMDAcceptanceEvidence())
            ).build();
    }

    public static ConnectorBusinessMessage createInboundMessageWithoutBackendName() {
        return createInboundMessage().toBuilder()
                                     .backendName(null)
                                     .build();
    }

    public static ConnectorBusinessMessage
        createInboundMessageWithoutBackendNameAndConversationIdentifier() {
        return createInboundMessageWithoutBackendName()
            .toBuilder()
            .backendName(null)
            .as4Properties(AS4PropertiesTestFixtures.defaultAS4Properties()
                                                    .conversationIdentifier(null)
                                                    .build())
            .build();
    }

    public static ConnectorBusinessMessage createOutboundMessageWithoutGatewayName() {
        return backendToGatewayMessage().gatewayName(null).build();
    }

    public static ConnectorBusinessMessage createEmptyFromPartyOutboundMessage() {
        return backendToGatewayMessage()
            .as4Properties(
                AS4PropertiesTestFixtures.defaultAS4Properties()
                                         .fromParty(
                                             PartyTestFixtures.createFromParty()
                                                              .toBuilder()
                                                              .identifierType("")
                                                              .build())
                                         .build()
            )
            .build();
    }

    public static ConnectorBusinessMessage createEmptyToPartyOutboundMessage() {
        return backendToGatewayMessage()
            .as4Properties(
                AS4PropertiesTestFixtures.defaultAS4Properties()
                                         .toParty(PartyTestFixtures.createToParty()
                                                                   .toBuilder()
                                                                   .identifierType("")
                                                                   .build())
                                         .build()
            )
            .build();
    }

    public static ConnectorBusinessMessage createInvalidFromPartyOutboundMessage() {
        return backendToGatewayMessage()
            .as4Properties(
                AS4PropertiesTestFixtures.defaultAS4Properties()
                                         .fromParty(PartyTestFixtures.createToParty())
                                         .build()
            )
            .build();
    }

    public static ConnectorBusinessMessage createInvalidToPartyOutboundMessage() {
        return backendToGatewayMessage()
            .as4Properties(
                AS4PropertiesTestFixtures.defaultAS4Properties()
                                         .toParty(PartyTestFixtures.createFromParty())
                                         .build()
            ).build();
    }

    public static ConnectorBusinessMessage createRejectedMessage() {
        var evidence = EvidenceTestFixtures.createSubmissionRejectionEvidence();

        return backendToGatewayMessage()
            .evidences(List.of(evidence))
            .transportedEvidences(List.of(evidence))
            .rejectedAt(FixtureTimes.NOW)
            .build();
    }

    public static ConnectorBusinessMessage createConfirmedMessage() {
        var evidence = EvidenceTestFixtures.createSubmissionAcceptanceEvidence();

        return backendToGatewayMessage()
            .evidences(List.of(evidence))
            .transportedEvidences(List.of(evidence))
            .confirmedAt(FixtureTimes.NOW)
            .build();
    }

    public static ConnectorBusinessMessage createMessageWithSubmissionAcceptanceEvidence() {
        var evidence = EvidenceTestFixtures.createSubmissionAcceptanceEvidence();

        return backendToGatewayMessage()
            .transportedEvidences(List.of(evidence))
            .build();
    }

    // a message created by a backend and sent to the gateway, i.e. an outbound message
    private static ConnectorBusinessMessage.ConnectorBusinessMessageBuilder
        backendToGatewayMessage() {
        return ConnectorBusinessMessage
            .builder()
            .businessDomainIdentifier(
                BusinessDomainTestFixtures.createDefaultBusinessDomain()
                                          .identifier()
            )
            .businessContent(MessageContentTestFixtures.createContent())
            .identifier(MESSAGE_IDENTIFIER)
            .backendMessageIdentifier(BACKEND_MESSAGE_IDENTIFIER)
            .backendName(LinkPartnerTestFixtures.ALICE_BACKEND_NAME)
            .gatewayName(ConnectorDefaults.DEFAULT_GATEWAY_NAME)
            .as4Properties(AS4PropertiesTestFixtures.defaultAS4Properties().build())
            .direction(ConnectorMessageDirection.BACKEND_TO_GATEWAY)
            .status(ConnectorBusinessMessageStatus.CREATED)
            .evidences(List.of())
            .transportedEvidences(List.of())
            .createdAt(FixtureTimes.NOW)
            .updatedAt(FixtureTimes.NOW);
    }
}
