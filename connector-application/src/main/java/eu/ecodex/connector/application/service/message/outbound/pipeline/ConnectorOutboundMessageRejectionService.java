/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.message.outbound.pipeline;

import eu.ecodex.connector.application.port.api.message.pipeline.ConnectorMessageStep;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.domain.model.message.ConnectorEvidenceMessage;
import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the {@code SUBMISSION_REJECTION} evidence of an outbound message and sends it to the
 * backend, in a transaction of its own.
 *
 * <p>The pipeline fails by throwing an exception, which rolls back its transaction: the evidence
 * and its submission would be rolled back with it. Running in a new transaction lets them commit
 * independently of that rollback.
 */
@Service
public class ConnectorOutboundMessageRejectionService {
    private final ConnectorMessageStep<ConnectorBusinessMessage, ConnectorEvidenceMessage>
        rejectionStep;
    private final ConnectorMessageStep<ConnectorMessage, ConnectorMessage> linkSubmissionStep;

    /**
     * Creates the service.
     *
     * @param rejectionStep      the step creating the rejection evidence message
     * @param linkSubmissionStep the step submitting a message to its link partner
     */
    public ConnectorOutboundMessageRejectionService(
        @Qualifier("connectorOutboundMessageRejectionStep")
        ConnectorMessageStep<ConnectorBusinessMessage, ConnectorEvidenceMessage> rejectionStep,
        @Qualifier("connectorMessageLinkSubmissionStep")
        ConnectorMessageStep<ConnectorMessage, ConnectorMessage> linkSubmissionStep) {
        this.rejectionStep = rejectionStep;
        this.linkSubmissionStep = linkSubmissionStep;
    }

    /**
     * Creates the rejection evidence of the message and sends it to the backend.
     *
     * @param message the message which could not be submitted
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void reject(@NonNull ConnectorBusinessMessage message) {
        var rejectionMessage = this.rejectionStep.execute(message);
        this.linkSubmissionStep.execute(rejectionMessage);
    }
}
