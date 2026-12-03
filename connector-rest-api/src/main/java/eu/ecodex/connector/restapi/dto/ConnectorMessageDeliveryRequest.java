/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.restapi.dto;

import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessageStatus;
import eu.ecodex.connector.domain.model.message.ConnectorMessageAS4Properties;
import eu.ecodex.connector.domain.model.message.ConnectorMessageDirection;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorMessageEvidence;
import java.time.Instant;
import java.util.List;
import lombok.Builder;

/**
 * Backend should implement this class in order to process delivery message pushed by the connector.
 */
@Builder
public record ConnectorMessageDeliveryRequest(
    String businessDomainIdentifier,
    String identifier,
    String backendMessageIdentifier,
    String backendName,
    String gatewayName,
    ConnectorMessageAS4Properties as4Properties,
    ConnectorMessageDirection direction,
    ConnectorBusinessMessageStatus status,
    List<ConnectorMessageEvidence> transportedEvidences,
    boolean delivered,
    Instant createdAt,
    Instant updatedAt,
    Instant deletedAt,
    Instant rejectedAt,
    Instant confirmedAt,
    Instant deliveredToLinkPartnerAt) {
}
