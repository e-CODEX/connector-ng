/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.soap.controller;

import eu.ecodex.connector.application.port.api.message.outbound.ConnectorOutboundBusinessMessageReceiver;
import eu.ecodex.connector.application.port.api.message.outbound.ConnectorOutboundEvidenceMessageReceiver;
import eu.ecodex.connector.application.port.api.transport.ConnectorAckMessageTransportStep;
import eu.ecodex.connector.application.port.api.transport.ConnectorListPendingTransportSteps;
import eu.ecodex.connector.application.port.api.transport.ConnectorListPendingTransportStepsIds;
import eu.ecodex.connector.application.port.api.transport.ConnectorRetrieveMessageByTransportId;
import eu.ecodex.connector.application.port.api.transport.ConnectorSetMessagesTransportStepToPull;
import eu.ecodex.connector.application.port.api.transport.command.UpdateMessageTransportCommand;
import eu.ecodex.connector.domain.model.message.ConnectorMessageError;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStep;
import eu.ecodex.connector.domain.transition.DomibsConnectorAcknowledgementType;
import eu.ecodex.connector.domain.transition.DomibusConnectorBackendWebService;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageErrorType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageResponseType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessagesType;
import eu.ecodex.connector.domain.transition.EmptyRequestType;
import eu.ecodex.connector.domain.transition.GetMessageByIdRequest;
import eu.ecodex.connector.domain.transition.ListPendingMessageIdsResponse;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorBackendClientVerifier;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.exception.ConnectorBadRequestException;
import eu.ecodex.connector.infrastructure.adapter.in.web.soap.helper.ConnectorSOAPMessageRequestChecker;
import eu.ecodex.connector.infrastructure.adapter.in.web.soap.helper.ConnectorSOAPSubmissionUploader;
import eu.ecodex.connector.infrastructure.adapter.in.web.soap.helper.MessageHelpers;
import eu.ecodex.connector.infrastructure.adapter.in.web.soap.interceptor.ProcessMessageAfterDownload;
import eu.ecodex.connector.infrastructure.adapter.in.web.soap.interceptor.ProcessMessagesAfterDownload;
import eu.ecodex.connector.infrastructure.helper.LegacyMessageHelper;
import jakarta.annotation.Resource;
import jakarta.xml.ws.WebServiceContext;
import jakarta.xml.ws.soap.MTOM;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.apache.cxf.jaxws.context.WrappedMessageContext;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * Spring-managed web service controller responsible for handling backend message submissions for
 * the connector.
 *
 * <p>This component implements {@link DomibusConnectorBackendWebService}
 * and acts as the integration entry point between backend systems and the connector domain.
 */
@Slf4j
@MTOM
@Component
public class ConnectorBackendWebServiceController implements DomibusConnectorBackendWebService {
    private static final String APPLICATION_EXCEPTION_PACKAGE =
        "eu.ecodex.connector.application.exception";
    private static final String GENERIC_FAILURE_MESSAGE = "The message could not be processed";

    private final ConnectorOutboundBusinessMessageReceiver businessMessageReceiver;
    private final ConnectorOutboundEvidenceMessageReceiver outboundEvidenceMessageProcessor;
    private final ConnectorListPendingTransportStepsIds listPendingMessageIds;
    private final ConnectorListPendingTransportSteps listPendingMessages;
    private final ConnectorRetrieveMessageByTransportId retrieveMessageByTransportId;
    private final ConnectorSetMessagesTransportStepToPull changePendingMessagesStatus;
    private final ConnectorAckMessageTransportStep ackMessageTransportStep;
    private final ConnectorBackendClientVerifier backendClientVerifier;
    private final LegacyMessageHelper legacyMessageHelper;
    private final ConnectorSOAPSubmissionUploader submissionUploader;
    private WebServiceContext webServiceContext;

    /**
     * Creates the controller of the backend web service, which lets a backend system exchange
     * messages with the connector: submit outbound business and evidence messages, upload
     * attachments, retrieve the pending messages, and acknowledge their transport.
     *
     * @param businessMessageReceiver          the use case that receives outbound business messages
     *                                         and prepares them for dispatch (must not be null)
     * @param outboundEvidenceMessageProcessor the use case that receives the outbound evidence
     *                                         trigger messages submitted by the backend (must not
     *                                         be null)
     * @param listPendingMessageIds            the use case that lists the identifiers of the
     *                                         pending transport steps of a backend (must not be
     *                                         null)
     * @param listPendingMessages              the use case that lists the pending transport steps
     *                                         of a backend, each carrying the message to retrieve
     *                                         (must not be null)
     * @param retrieveMessageByTransportId     the use case that retrieves a message by its
     *                                         transport identifier (must not be null)
     * @param changePendingMessagesStatus      the use case that marks the pending messages of a
     *                                         backend as ready to be downloaded (must not be null)
     * @param ackMessageTransportStep          the use case that updates the transport status of a
     *                                         message when the backend acknowledges it (must not be
     *                                         null)
     * @param backendClientVerifier            the verifier that checks that a request comes from a
     *                                         known backend client (must not be null)
     * @param legacyMessageHelper              the helper that converts messages to and from the
     *                                         legacy message format (must not be null)
     * @param submissionUploader               the uploader of the files of a submitted message
     *                                         (must not be null)
     */
    public ConnectorBackendWebServiceController(
        ConnectorOutboundBusinessMessageReceiver businessMessageReceiver,
        ConnectorOutboundEvidenceMessageReceiver outboundEvidenceMessageProcessor,
        ConnectorListPendingTransportStepsIds listPendingMessageIds,
        ConnectorListPendingTransportSteps listPendingMessages,
        ConnectorRetrieveMessageByTransportId retrieveMessageByTransportId,
        ConnectorSetMessagesTransportStepToPull changePendingMessagesStatus,
        ConnectorAckMessageTransportStep ackMessageTransportStep,
        ConnectorBackendClientVerifier backendClientVerifier,
        LegacyMessageHelper legacyMessageHelper,
        ConnectorSOAPSubmissionUploader submissionUploader) {
        this.businessMessageReceiver = businessMessageReceiver;
        this.outboundEvidenceMessageProcessor = outboundEvidenceMessageProcessor;
        this.listPendingMessageIds = listPendingMessageIds;
        this.listPendingMessages = listPendingMessages;
        this.retrieveMessageByTransportId = retrieveMessageByTransportId;
        this.changePendingMessagesStatus = changePendingMessagesStatus;
        this.ackMessageTransportStep = ackMessageTransportStep;
        this.backendClientVerifier = backendClientVerifier;
        this.legacyMessageHelper = legacyMessageHelper;
        this.submissionUploader = submissionUploader;
    }

    /**
     * Returns the identifier the backend gave to the request, which the answer gives back so that
     * the backend can match it. The request may be too incomplete to have one.
     */
    private static String backendMessageIdOf(DomibusConnectorMessageType request) {
        if (request == null || request.getMessageDetails() == null) {
            return null;
        }

        return request.getMessageDetails().getBackendMessageId();
    }

    /**
     * Tells whether the failure comes from the request and not from the connector: an error of the
     * connector's own, or an incomplete request. Its message is written for the backend.
     */
    private static boolean isClientError(Exception exception) {
        return exception instanceof ConnectorBadRequestException
            || exception.getClass().getPackageName().startsWith(APPLICATION_EXCEPTION_PACKAGE);
    }

    /**
     * Logs a failed operation once: a client error as a warning, as it is not a fault of the
     * connector, anything else as an error with its stack trace.
     */
    private static void logFailure(String operation, Exception exception) {
        if (isClientError(exception)) {
            log.warn(
                "Request to {} via SOAP endpoint refused: {}", operation, exception.getMessage()
            );
        } else {
            log.error("Error {} via SOAP endpoint", operation, exception);
        }
    }

    static String resultMessageOf(Exception exception) {
        return isClientError(exception) && exception.getMessage() != null
            ? exception.getMessage()
            : GENERIC_FAILURE_MESSAGE;
    }

    @Resource
    public void setWsContext(WebServiceContext webServiceContext) {
        this.webServiceContext = webServiceContext;
    }

    @Override
    public EmptyRequestType acknowledgeMessage(DomibusConnectorMessageResponseType responseType) {
        try {
            var backendClientName = getBackendClientName();
            var commandBuilder = UpdateMessageTransportCommand
                .builder()
                .linkPartnerName(backendClientName);

            if (responseType.isResult()) {
                commandBuilder.status(ConnectorMessageTransportStatus.DELIVERED);
                commandBuilder.remoteMessageIdentifier(responseType.getAssignedMessageId());
                commandBuilder.errors(null);
            } else {
                commandBuilder.status(ConnectorMessageTransportStatus.FAILED);
                commandBuilder.errors(toDomainErrors(responseType.getMessageErrors()));
            }

            ackMessageTransportStep.execute(
                responseType.getResponseForMessageId(),
                commandBuilder.build()
            );

            return new EmptyRequestType();
        } catch (RuntimeException e) {
            logFailure("acknowledging a message", e);

            throw e;
        }
    }

    @Override
    public ListPendingMessageIdsResponse listPendingMessageIds(
        EmptyRequestType listPendingMessageIdsRequest) {
        try {
            var backendClientName = getBackendClientName();
            var response = new ListPendingMessageIdsResponse();
            response.getMessageTransportIds().addAll(
                listPendingMessageIds.execute(backendClientName)
            );

            return response;
        } catch (RuntimeException e) {
            logFailure("listing the pending messages of the connector", e);

            throw e;
        }
    }

    @Override
    public DomibusConnectorMessageType getMessageById(GetMessageByIdRequest getMessageByIdRequest) {
        try {
            var backendClientName = getBackendClientName();
            var transportIdentifier = getMessageByIdRequest.getMessageTransportId();
            var message = retrieveMessageByTransportId.execute(
                transportIdentifier, backendClientName);

            // add post invoke message processor
            var messageContext = webServiceContext.getMessageContext();
            var wrappedMessageContext = (WrappedMessageContext) messageContext;
            var interceptor = new ProcessMessageAfterDownload(
                message,
                backendClientName,
                ackMessageTransportStep
            );
            wrappedMessageContext.getWrappedMessage().getInterceptorChain().add(interceptor);

            return this.legacyMessageHelper.convertMessage(message);
        } catch (RuntimeException e) {
            logFailure("retrieving a message from the connector", e);

            throw e;
        }
    }

    @Override
    public DomibusConnectorMessagesType requestMessages(EmptyRequestType requestMessagesRequest) {
        try {
            var backendClientName = getBackendClientName();
            var messages = this.listPendingMessages.execute(backendClientName);
            var legacyMessages = messages
                .stream()
                .map(step -> this.legacyMessageHelper.convertMessage(step.transportedMessage()))
                .toList();

            var response = new DomibusConnectorMessagesType();
            response.getMessages().addAll(legacyMessages);

            // add post invoke message processor
            var messageContext = webServiceContext.getMessageContext();
            var wrappedMessageContext = (WrappedMessageContext) messageContext;
            var interceptor = new ProcessMessagesAfterDownload(
                backendClientName,
                messages.stream().map(ConnectorMessageTransportStep::identifier).toList(),
                changePendingMessagesStatus
            );
            wrappedMessageContext.getWrappedMessage().getInterceptorChain().add(interceptor);

            return response;
        } catch (RuntimeException e) {
            logFailure("requesting messages from the connector", e);

            throw e;
        }
    }

    @Override
    public DomibsConnectorAcknowledgementType submitMessage(
        DomibusConnectorMessageType submitMessageRequest) {
        var answer = new DomibsConnectorAcknowledgementType();

        try {
            var backendClientName = getBackendClientName();
            ConnectorSOAPMessageRequestChecker.checkRequest(submitMessageRequest);

            if (MessageHelpers.isEvidenceTriggerRequest(submitMessageRequest)) {
                var evidenceMessageCommand = MessageHelpers.toEvidenceTriggerCommand(
                    submitMessageRequest,
                    backendClientName
                );
                var createdMessage = this.outboundEvidenceMessageProcessor.execute(
                    evidenceMessageCommand
                );
                answer.setMessageId(createdMessage.identifier());
            } else {
                ConnectorSOAPMessageRequestChecker.checkBusinessMessage(submitMessageRequest);
                var uploaded = submissionUploader.upload(submitMessageRequest);
                var parsedMessage = MessageHelpers.toBusinessCommand(
                    submitMessageRequest,
                    uploaded.attachments(),
                    uploaded.businessContent(),
                    uploaded.businessDocument(),
                    uploaded.detachedSignature(),
                    backendClientName
                );

                var createdMessage = this.businessMessageReceiver.execute(parsedMessage);
                answer.setMessageId(createdMessage.identifier());
            }

            answer.setResult(true);
        } catch (Exception e) {
            logFailure("submitting a message to the connector", e);
            answer.setResult(false);
            answer.setMessageId(backendMessageIdOf(submitMessageRequest));
            answer.setResultMessage(resultMessageOf(e));
        }

        return answer;
    }

    private List<ConnectorMessageError> toDomainErrors(
        List<DomibusConnectorMessageErrorType> errors) {
        if (errors == null) {
            return new ArrayList<>();
        }

        return errors.stream().map(
            error -> ConnectorMessageError.builder()
                                          .label(error.getErrorMessage())
                                          .details(error.getErrorDetails())
                                          .source(error.getErrorSource())
                                          .build()).toList();
    }

    private String getBackendClientName() {
        var userPrincipal = webServiceContext.getUserPrincipal();
        var certificateDn = userPrincipal != null ? userPrincipal.getName() : null;

        if (userPrincipal == null || !StringUtils.hasLength(certificateDn)) {
            var error = String.format(
                "Cannot handle request because userPrincipal is [%s] the certificate DN "
                    + "is [%s].",
                userPrincipal,
                certificateDn
            );
            log.error(error);
            throw new IllegalStateException(error);
        }

        var backendClientName = this.backendClientVerifier.getBackendClient(certificateDn);

        if (backendClientName == null) {
            var error = String.format(
                "Cannot handle request because the certificate DN [%s] is not registered as "
                    + "backend client.",
                certificateDn
            );
            log.error(error);
            throw new IllegalStateException(error);
        }

        log.debug("Link partner name is [{}]", backendClientName);

        return backendClientName;
    }
}
