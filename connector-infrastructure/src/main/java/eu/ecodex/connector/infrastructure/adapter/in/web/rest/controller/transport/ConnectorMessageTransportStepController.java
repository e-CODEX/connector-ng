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

import eu.ecodex.connector.application.port.api.transport.ConnectorAckMessageTransportStep;
import eu.ecodex.connector.application.port.api.transport.ConnectorListPendingTransportStepsIds;
import eu.ecodex.connector.application.port.api.transport.command.UpdateMessageTransportCommand;
import eu.ecodex.connector.domain.model.message.ConnectorMessageError;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorBackendClientVerifier;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.transport.ConnectorMessageTransportAckRequest;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.transport.ConnectorMessageTransportSubmissionError;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.transport.ConnectorMessageTransportSubmissionStatus;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.bind.annotation.RestController;

/**
 * Defines the REST controller for managing messages transport steps within the connector system.
 */
@RestController
public class ConnectorMessageTransportStepController implements ConnectorMessageTransportStepApi {
    private final ConnectorBackendClientVerifier backendClientVerifier;
    private final ConnectorListPendingTransportStepsIds listPendingMessageIds;
    private final ConnectorAckMessageTransportStep ackMessageTransportStep;

    /**
     * Creates the controller.
     *
     * @param backendClientVerifier   verifies that the calling backend client is known and allowed
     * @param listPendingMessageIds   lists the identifiers of the pending transport steps
     * @param ackMessageTransportStep acknowledges a message transport step
     */
    public ConnectorMessageTransportStepController(
        ConnectorBackendClientVerifier backendClientVerifier,
        ConnectorListPendingTransportStepsIds listPendingMessageIds,
        ConnectorAckMessageTransportStep ackMessageTransportStep) {
        this.backendClientVerifier = backendClientVerifier;
        this.listPendingMessageIds = listPendingMessageIds;
        this.ackMessageTransportStep = ackMessageTransportStep;
    }

    @Override
    public List<String> listPendingTransportStepsIds() {
        var backendClientName = this.backendClientVerifier.getAuthenticatedBackendClient();
        return listPendingMessageIds.execute(backendClientName);
    }

    @Override
    public void acknowledgePulledTransportStepMessage(
        String identifier,
        ConnectorMessageTransportAckRequest request) {
        var backendClientName = this.backendClientVerifier.getAuthenticatedBackendClient();

        var commandBuilder = UpdateMessageTransportCommand
            .builder()
            .linkPartnerName(backendClientName);
        if (request.status() == ConnectorMessageTransportSubmissionStatus.SUCCESS) {
            commandBuilder.status(ConnectorMessageTransportStatus.DELIVERED);
            commandBuilder.remoteMessageIdentifier(request.assignedBackendMessageIdentifier());
            commandBuilder.errors(null);
        } else {
            commandBuilder.status(ConnectorMessageTransportStatus.FAILED);
            commandBuilder.errors(toDomainErrors(request.errors()));
        }

        ackMessageTransportStep.execute(identifier, commandBuilder.build());
    }

    private List<ConnectorMessageError> toDomainErrors(
        List<ConnectorMessageTransportSubmissionError> errors) {
        if (errors == null) {
            return new ArrayList<>();
        }

        return errors.stream().map(
            error -> ConnectorMessageError.builder()
                                          .label(error.label())
                                          .details(error.details())
                                          .source(error.source())
                                          .build()).toList();
    }
}
