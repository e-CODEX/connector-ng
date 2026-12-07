/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.spi.message;

import jakarta.annotation.Nullable;
import lombok.Builder;

/**
 * Answer of a backend to the submission of a message.
 *
 * @param accepted          whether the backend accepted the message
 * @param backendIdentifier the identifier the backend gave to the message, if any
 * @param resultMessage     the explanation of the backend, typically set when it rejected the
 *                          message
 */
@Builder
public record ConnectorBackendSubmissionOutcome(
    boolean accepted,
    @Nullable String backendIdentifier,
    @Nullable String resultMessage
) {
}
