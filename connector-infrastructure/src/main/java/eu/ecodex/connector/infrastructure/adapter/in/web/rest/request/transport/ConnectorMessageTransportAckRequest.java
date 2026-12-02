/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.transport;

import eu.ecodex.connector.infrastructure.adapter.in.web.rest.validator.constraints.ValidConnectorMessageTransportAckRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/**
 * The acknowledgement a backend sends once it has processed a transport step it pulled.
 *
 * <p>With the status {@code SUCCESS}, the backend must give the identifier it assigned to the
 * message and no errors. With the status {@code FAILURE}, it must give at least one error. See
 * {@link ValidConnectorMessageTransportAckRequest}.
 *
 * @param status                           the outcome of the processing of the message (required)
 * @param assignedBackendMessageIdentifier the identifier the backend assigned to the message;
 *                                         required when the status is {@code SUCCESS}
 * @param errors                           the errors the backend met; required when the status is
 *                                         {@code FAILURE}, and empty otherwise
 */
@ValidConnectorMessageTransportAckRequest
public record ConnectorMessageTransportAckRequest(
    @NotNull
    ConnectorMessageTransportSubmissionStatus status,

    String assignedBackendMessageIdentifier,

    List<@NotNull @Valid ConnectorMessageTransportSubmissionError> errors
) {
}
