/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.transport;

import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.transport.ConnectorMessageTransportAckRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Defines the REST API for managing connector messages transport step.
 */
@Tag(name = "TransportStep", description = "API for managing message transport step.")
@RequestMapping("/api/v1/transport-steps")
public interface ConnectorMessageTransportStepApi {
    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/pending")
    @Operation(summary = "List pending transport steps")
    @ApiResponse(responseCode = "401", description = "Unauthorized")
    List<String> listPendingTransportStepsIds();

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/{identifier}/acknowledge")
    @Operation(
        summary = "Acknowledge a pulled transport step message",
        description = """
            Tells the connector how the backend handled a message it pulled.
            
            The `status` is required and tells which other fields are expected:
            
            - `SUCCESS`: `assignedBackendMessageIdentifier`, the identifier the backend assigned \
            to the message, is required and must not be blank. `errors` must be empty.
            - `FAILURE`: `errors` must hold at least one error. Each error needs a `label`, \
            `details` and `source`, none of them blank.
            
            The transport step must belong to the calling backend, otherwise it is reported as \
            not found. An answer sent again once the step is delivered is ignored."""
    )
    @ApiResponse(responseCode = "204", description = "Acknowledged")
    @ApiResponse(
        responseCode = "400",
        description = "Invalid acknowledgement: missing or unknown status, or fields that do "
            + "not match the status"
    )
    @ApiResponse(responseCode = "401", description = "Unauthorized")
    @ApiResponse(
        responseCode = "404",
        description = "No transport step with this identifier for the calling backend"
    )
    void acknowledgePulledTransportStepMessage(
        @PathVariable String identifier,
        @Valid @RequestBody ConnectorMessageTransportAckRequest request);
}
