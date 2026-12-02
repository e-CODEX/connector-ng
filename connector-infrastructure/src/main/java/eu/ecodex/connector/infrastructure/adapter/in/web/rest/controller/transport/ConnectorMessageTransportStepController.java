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

import eu.ecodex.connector.application.port.api.transport.ConnectorListPendingTransportStepsIds;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorBackendClientVerifier;
import java.util.List;
import org.springframework.web.bind.annotation.RestController;

/**
 * Defines the REST controller for managing messages transport steps within the connector system.
 */
@RestController
public class ConnectorMessageTransportStepController implements ConnectorMessageTransportStepApi {
    private final ConnectorBackendClientVerifier backendClientVerifier;
    private final ConnectorListPendingTransportStepsIds listPendingMessageIds;

    public ConnectorMessageTransportStepController(
        ConnectorBackendClientVerifier backendClientVerifier,
        ConnectorListPendingTransportStepsIds listPendingMessageIds) {
        this.backendClientVerifier = backendClientVerifier;
        this.listPendingMessageIds = listPendingMessageIds;
    }

    @Override
    public List<String> listPendingTransportStepsIds() {
        var backendClientName = this.backendClientVerifier.getAuthenticatedBackendClient();
        return listPendingMessageIds.execute(backendClientName);
    }
}
