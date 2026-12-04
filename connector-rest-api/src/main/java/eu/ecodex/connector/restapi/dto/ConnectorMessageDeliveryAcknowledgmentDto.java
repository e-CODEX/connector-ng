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

import jakarta.annotation.Nullable;
import jakarta.validation.constraints.NotNull;

/***
 * Backend system send acknowledgment to the message delivered by the connector system.
 *
 * @param result set to true if successful else false
 * @param resultMessage message associated to the result
 * @param messageIdentifier the original message identifier
 * @param backendIdentifier the Backend system identifier sent by the backend
 */
public record ConnectorMessageDeliveryAcknowledgmentDto(
    @NotNull boolean result,
    @Nullable String resultMessage,
    @NotNull String messageIdentifier,
    @NotNull String backendIdentifier) {
}
