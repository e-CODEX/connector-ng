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

import eu.ecodex.connector.application.exception.linkpartner.ConnectorGatewaySubmissionException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageNotFoundException;
import eu.ecodex.connector.application.port.api.message.pipeline.ConnectorMessagePipeline;
import eu.ecodex.connector.application.port.api.message.pipeline.ConnectorMessageStep;
import eu.ecodex.connector.application.util.ConnectorBusinessDomainUtil;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.domain.model.message.ConnectorEvidenceMessage;
import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorEvidenceType;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;

/**
 * Processes outbound connector messages within the system.
 *
 * <p>This class plays a key role in handling messages that are intended to be sent externally. It
 * is part of the outbound message processing pipeline, supporting the application domain by
 * implementing the {@link ConnectorMessagePipeline} interface.
 *
 * <p>Thread-Safety: While this class does not maintain an internal state, coordination for message
 * processing is required in multithreaded environments to handle thread-specific message attributes
 * if applicable.
 */
@Slf4j
public class ConnectorOutboundMessagePipeline implements ConnectorMessagePipeline {
    private final ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage>
        rejectionGuardStep;
    private final ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage>
        validationStep;
    private final ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage>
        securityStep;
    private final ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage>
        gatewayValidationStep;
    private final ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage>
        ebmsIdStep;
    private final ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage>
        acceptanceStep;
    private final ConnectorMessageStep<ConnectorBusinessMessage, ConnectorEvidenceMessage>
        confirmationStep;
    private final ConnectorOutboundMessageRejectionService rejectionService;
    private final ConnectorMessageStep<ConnectorMessage, ConnectorMessage> linkSubmissionStep;

    /**
     * Constructor for the ConnectorOutboundMessagePipeline class.
     *
     * @param rejectionGuardStep    the step refusing a message which was already rejected, so that
     *                              it is not processed again, must not be null.
     * @param validationStep        the validation step for outbound messages ensuring compliance
     *                              with required standards and formats must not be null.
     * @param securityStep          the security step for outbound messages handling tasks such as
     *                              encryption or signature validation, must not be null.
     * @param gatewayValidationStep the gateway validation step for outbound messages, responsible
     *                              for verifying gateway-specific requirements, must not be null.
     * @param ebmsIdStep            the EBMS-ID step for outbound messages,
     * @param acceptanceStep        the submission acceptance step for outbound messages,
     *                              responsible for approving the message for delivery, must not be
     *                              null.
     * @param confirmationStep      the confirmation step for outbound messages handling the process
     *                              of confirming successful message delivery; must not be null.
     * @param rejectionService      the service creating and sending, in a transaction of its own,
     *                              the rejection evidence of a message which could not be
     *                              submitted; must not be null.
     * @param linkSubmissionStep    the service responsible for submitting the processed message to
     *                              the appropriate endpoint or next stage; must not be null.
     */
    public ConnectorOutboundMessagePipeline(
        ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage> rejectionGuardStep,
        ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage> validationStep,
        ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage> securityStep,
        ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage>
            gatewayValidationStep,
        ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage> ebmsIdStep,
        ConnectorMessageStep<ConnectorBusinessMessage, ConnectorBusinessMessage> acceptanceStep,
        ConnectorMessageStep<ConnectorBusinessMessage, ConnectorEvidenceMessage> confirmationStep,
        ConnectorOutboundMessageRejectionService rejectionService,
        ConnectorMessageStep<ConnectorMessage, ConnectorMessage> linkSubmissionStep) {
        this.rejectionGuardStep = rejectionGuardStep;
        this.validationStep = validationStep;
        this.securityStep = securityStep;
        this.gatewayValidationStep = gatewayValidationStep;
        this.ebmsIdStep = ebmsIdStep;
        this.acceptanceStep = acceptanceStep;
        this.confirmationStep = confirmationStep;
        this.rejectionService = rejectionService;
        this.linkSubmissionStep = linkSubmissionStep;
    }

    @Override
    public void process(@NonNull ConnectorBusinessMessage message) {
        log.info(
            "Start processing outbound connector business message: [{}]", message.identifier()
        );

        // a message which was already rejected is not processed again, and gets no new rejection
        this.rejectionGuardStep.execute(message);

        try {
            ConnectorBusinessDomainUtil.setCurrentBusinessDomain(
                message.businessDomainIdentifier()
            );
            var outboundMessage = this.validationStep.execute(message);
            // validate the ASIC-S container
            outboundMessage = this.securityStep.execute(outboundMessage);
            outboundMessage = this.gatewayValidationStep.execute(outboundMessage);
            outboundMessage = this.ebmsIdStep.execute(outboundMessage);

            outboundMessage = this.acceptanceStep.execute(outboundMessage);

            // submit the message to the gateway
            this.linkSubmissionStep.execute(outboundMessage);

            // submit SUBMISSION_ACCEPTANCE evidence message back to the backend
            var confirmationMessage = this.confirmationStep.execute(outboundMessage);

            this.linkSubmissionStep.execute(confirmationMessage);

            log.info("End processing outbound connector message: [{}]", message.identifier());
        } catch (ConnectorMessageNotFoundException e) {
            // the message is not visible in the database yet, which is transient: it is processed
            // again, and the backend is not told that the submission was rejected
            log.warn(
                "Outbound message [{}] is not stored yet, it will be processed again",
                message.identifier()
            );
            throw e;
        } catch (Exception e) {
            log.error(
                "Processing of message [{}] failed, sending the [{}] evidence to the backend",
                message.identifier(), ConnectorEvidenceType.SUBMISSION_REJECTION, e
            );
            sendRejection(message, e);

            // the message is dead-lettered once redelivered: it stays in the DLQ for diagnosis
            // and cannot be processed again, as the backend has already been told
            throw new ConnectorGatewaySubmissionException(
                "Message submission to gateway failed", e
            );
        } finally {
            ConnectorBusinessDomainUtil.setCurrentBusinessDomain(null);
        }
    }

    /**
     * Sends the rejection evidence in a transaction of its own. A failure to send it is only
     * logged: the original failure is thrown by the caller anyway, and the message is retried.
     */
    private void sendRejection(ConnectorBusinessMessage message, Exception cause) {
        try {
            this.rejectionService.reject(message);
        } catch (Exception rejectionFailure) {
            rejectionFailure.addSuppressed(cause);
            log.error(
                "Rejection evidence of message [{}] could not be sent", message.identifier(),
                rejectionFailure
            );
        }
    }
}
