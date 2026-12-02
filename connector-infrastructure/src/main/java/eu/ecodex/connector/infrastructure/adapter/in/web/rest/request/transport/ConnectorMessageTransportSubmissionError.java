/*
 * Copyright 2025 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.transport;

import jakarta.validation.constraints.NotBlank;
import java.io.Serializable;
import lombok.Builder;

/**
 * An error a backend reports when it could not process a pulled message.
 *
 * <p>All the fields are required and must not be blank.
 *
 * @param label   short label of the error
 * @param details description of the error
 * @param source  the part of the backend which raised the error
 */
@Builder
public record ConnectorMessageTransportSubmissionError(
    @NotBlank
    String label,

    @NotBlank
    String details,

    @NotBlank
    String source
) implements Serializable {
}
