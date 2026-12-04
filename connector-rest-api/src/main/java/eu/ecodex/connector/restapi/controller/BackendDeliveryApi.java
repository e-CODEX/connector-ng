/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.restapi.controller;

import eu.ecodex.connector.restapi.dto.ConnectorMessageDeliveryAcknowledgmentDto;
import eu.ecodex.connector.restapi.dto.ConnectorMessageDeliveryReply;
import eu.ecodex.connector.restapi.dto.ConnectorMessageDeliveryRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * The connector consumes messages and dispatches them to partner backends using this REST API.
 *
 * <p>Backend Delivery endpoint should be implemented by the partner backend and invoked by the
 * connector for message delivery.
 */
@RequestMapping(value = "/api/v1/messages",
    consumes = MediaType.APPLICATION_JSON_VALUE,
    produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "Backend delivery", description = "Api for managing message delivery to a partner")
public interface BackendDeliveryApi {

    @Operation(
        summary = "Receive a pushed message from the Connector",
        description = "Endpoint implemented by the partner backend."
    )
    @ApiResponse(responseCode = "400", description = "Bad Request")
    @ApiResponse(responseCode = "401", description = "Unauthorized")
    @PostMapping("/delivery")
    ResponseEntity<ConnectorMessageDeliveryAcknowledgmentDto> acknowledgeDelivery(
        @RequestHeader("X-API-Key") String apiKey,
        @Valid @RequestBody ConnectorMessageDeliveryRequest request);

    @Operation(summary = "Notify of processing result")
    @PostMapping(value = "/delivery/reply")
    ResponseEntity<Void> replyDelivery(@Valid @RequestBody ConnectorMessageDeliveryReply reply);
}
