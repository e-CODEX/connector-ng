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

import eu.ecodex.connector.application.port.api.attachment.ConnectorUploadAttachments;
import eu.ecodex.connector.application.port.api.attachment.FileUploadCommand;
import eu.ecodex.connector.application.port.api.message.outbound.ConnectorOutboundBusinessMessageReceiver;
import eu.ecodex.connector.application.port.api.message.outbound.ConnectorOutboundEvidenceMessageReceiver;
import eu.ecodex.connector.application.port.api.transport.ConnectorAckMessageTransportStep;
import eu.ecodex.connector.application.port.api.transport.ConnectorListPendingTransportSteps;
import eu.ecodex.connector.application.port.api.transport.ConnectorListPendingTransportStepsIds;
import eu.ecodex.connector.application.port.api.transport.ConnectorRetrieveMessageByTransportId;
import eu.ecodex.connector.application.port.api.transport.ConnectorSetMessagesTransportStepToPull;
import eu.ecodex.connector.application.port.api.transport.command.UpdateMessageTransportCommand;
import eu.ecodex.connector.domain.model.message.ConnectorMessageError;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorMessageAttachment;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStep;
import eu.ecodex.connector.domain.transition.DomibsConnectorAcknowledgementType;
import eu.ecodex.connector.domain.transition.DomibusConnectorBackendWebService;
import eu.ecodex.connector.domain.transition.DomibusConnectorDetachedSignatureType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageAttachmentType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageContentType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageDocumentType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageErrorType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageResponseType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessagesType;
import eu.ecodex.connector.domain.transition.EmptyRequestType;
import eu.ecodex.connector.domain.transition.GetMessageByIdRequest;
import eu.ecodex.connector.domain.transition.ListPendingMessageIdsResponse;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorBackendClientVerifier;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.exception.ConnectorBadRequestException;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.exception.ConnectorInternalServerException;
import eu.ecodex.connector.infrastructure.adapter.in.web.soap.helper.ConnectorSOAPMessageAttachmentHelpers;
import eu.ecodex.connector.infrastructure.adapter.in.web.soap.helper.ConnectorSOAPMessageRequestChecker;
import eu.ecodex.connector.infrastructure.adapter.in.web.soap.helper.MessageHelpers;
import eu.ecodex.connector.infrastructure.adapter.in.web.soap.interceptor.ProcessMessageAfterDownload;
import eu.ecodex.connector.infrastructure.adapter.in.web.soap.interceptor.ProcessMessagesAfterDownload;
import eu.ecodex.connector.infrastructure.adapter.out.security.container.ConnectorContainerFileNames;
import eu.ecodex.connector.infrastructure.helper.LegacyMessageHelper;
import eu.europa.esig.dss.enumerations.MimeType;
import jakarta.activation.DataHandler;
import jakarta.annotation.Resource;
import jakarta.xml.ws.WebServiceContext;
import jakarta.xml.ws.soap.MTOM;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.extern.slf4j.Slf4j;
import org.apache.cxf.jaxws.context.WrappedMessageContext;
import org.apache.tika.Tika;
import org.springframework.http.MediaType;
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
    private static final String DEFAULT_BUSINESS_CONTENT_NAME = "businessContent.xml";
    // the name of the file which CXF generates for the content of an attachment part
    private static final String GENERATED_FILE_SUFFIX = "default.tmp";

    private final ConnectorOutboundBusinessMessageReceiver businessMessageReceiver;
    private final ConnectorOutboundEvidenceMessageReceiver outboundEvidenceMessageProcessor;
    private final ConnectorListPendingTransportStepsIds listPendingMessageIds;
    private final ConnectorListPendingTransportSteps listPendingMessages;
    private final ConnectorRetrieveMessageByTransportId retrieveMessageByTransportId;
    private final ConnectorUploadAttachments uploadAttachments;
    private final ConnectorSetMessagesTransportStepToPull changePendingMessagesStatus;
    private final ConnectorAckMessageTransportStep ackMessageTransportStep;
    private final ConnectorBackendClientVerifier backendClientVerifier;
    private final LegacyMessageHelper legacyMessageHelper;
    private final ConnectorSOAPMessageAttachmentHelpers attachmentHelpers;
    private final Tika tika;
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
     * @param uploadAttachments                the use case that uploads message attachments (must
     *                                         not be null)
     * @param changePendingMessagesStatus      the use case that marks the pending messages of a
     *                                         backend as ready to be downloaded (must not be null)
     * @param ackMessageTransportStep          the use case that updates the transport status of a
     *                                         message when the backend acknowledges it (must not be
     *                                         null)
     * @param backendClientVerifier            the verifier that checks that a request comes from a
     *                                         known backend client (must not be null)
     * @param legacyMessageHelper              the helper that converts messages to and from the
     *                                         legacy message format (must not be null)
     * @param attachmentHelpers                the helpers used to process the attachments of the
     *                                         requests (must not be null)
     */
    public ConnectorBackendWebServiceController(
        ConnectorOutboundBusinessMessageReceiver businessMessageReceiver,
        ConnectorOutboundEvidenceMessageReceiver outboundEvidenceMessageProcessor,
        ConnectorListPendingTransportStepsIds listPendingMessageIds,
        ConnectorListPendingTransportSteps listPendingMessages,
        ConnectorRetrieveMessageByTransportId retrieveMessageByTransportId,
        ConnectorUploadAttachments uploadAttachments,
        ConnectorSetMessagesTransportStepToPull changePendingMessagesStatus,
        ConnectorAckMessageTransportStep ackMessageTransportStep,
        ConnectorBackendClientVerifier backendClientVerifier,
        LegacyMessageHelper legacyMessageHelper,
        ConnectorSOAPMessageAttachmentHelpers attachmentHelpers) {
        this.businessMessageReceiver = businessMessageReceiver;
        this.outboundEvidenceMessageProcessor = outboundEvidenceMessageProcessor;
        this.listPendingMessageIds = listPendingMessageIds;
        this.listPendingMessages = listPendingMessages;
        this.retrieveMessageByTransportId = retrieveMessageByTransportId;
        this.uploadAttachments = uploadAttachments;
        this.changePendingMessagesStatus = changePendingMessagesStatus;
        this.ackMessageTransportStep = ackMessageTransportStep;
        this.backendClientVerifier = backendClientVerifier;
        this.legacyMessageHelper = legacyMessageHelper;
        this.attachmentHelpers = attachmentHelpers;
        this.tika = new Tika();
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

    /**
     * Gives the file name of the business content. The XML content of the request has no name of
     * its own: the name of its source is used when it is a usable one, and not the name of a file
     * which the web service generated.
     */
    static String businessContentFileName(String sourceName) {
        if (!StringUtils.hasText(sourceName)) {
            return DEFAULT_BUSINESS_CONTENT_NAME;
        }

        var name = StringUtils.getFilename(StringUtils.cleanPath(sourceName));

        if (name.endsWith(GENERATED_FILE_SUFFIX)
            || ConnectorContainerFileNames.violationOf(name).isPresent()) {
            return DEFAULT_BUSINESS_CONTENT_NAME;
        }

        return name;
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
                var uploaded = uploadFiles(submitMessageRequest);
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

    /**
     * Uploads all the files of the message in one call, so that they are saved together: either all
     * of them are registered, or none. The temp files are deleted whatever the outcome.
     */
    private UploadedFiles uploadFiles(DomibusConnectorMessageType request) {
        var commands = new ArrayList<FileUploadCommand>();

        try {
            var attachmentCommands = toFileUploadCommands(request.getMessageAttachments());
            commands.addAll(attachmentCommands);

            var businessContent = request.getMessageContent();
            var document = businessContent.getDocument();
            var detachedSignature = document != null ? document.getDetachedSignature() : null;

            if (document != null) {
                commands.add(toFileUploadCommand(document));
            }

            if (detachedSignature != null) {
                commands.add(toFileUploadCommand(detachedSignature));
            }

            commands.add(toFileUploadCommand(businessContent));

            var identifiers = uploadAttachments
                .execute(commands)
                .stream()
                .map(ConnectorMessageAttachment::identifier)
                .toList();

            var next = attachmentCommands.size();
            var documentIdentifier = document != null ? identifiers.get(next++) : null;
            var signatureIdentifier = detachedSignature != null ? identifiers.get(next++) : null;

            return new UploadedFiles(
                identifiers.subList(0, attachmentCommands.size()),
                identifiers.get(next),
                documentIdentifier,
                signatureIdentifier
            );
        } finally {
            commands.forEach(FileUploadCommand::cleanup);
        }
    }

    private FileUploadCommand toFileUploadCommand(
        DomibusConnectorMessageDocumentType pdfBusinessContent) {
        Path tempFile = null;

        try {
            tempFile = attachmentHelpers.dataHandlerToTempFile(pdfBusinessContent.getDocument());
            var file = tempFile.toFile();
            var contentType = getContentType(tempFile, pdfBusinessContent.getDocument());

            return FileUploadCommand
                .builder()
                .filename(StringUtils.cleanPath(pdfBusinessContent.getDocumentName()))
                .contentType(contentType)
                .size(file.length())
                .tempFileLocation(tempFile)
                .description("Registered business document")
                .build();
        } catch (Exception e) {
            deleteQuietly(tempFile, e);
            throw new ConnectorInternalServerException("Unable to read the business document", e);
        }
    }

    private FileUploadCommand toFileUploadCommand(
        DomibusConnectorDetachedSignatureType detachedSignature) {
        Path tempFile = null;

        try {
            var contentType = MimeType.fromMimeTypeString(
                detachedSignature.getMimeType().toString()
            ).getMimeTypeString();

            tempFile = attachmentHelpers.bytesToTempFile(
                detachedSignature.getDetachedSignature(),
                detachedSignature.getDetachedSignatureName()
            );
            var file = tempFile.toFile();

            return FileUploadCommand
                .builder()
                .filename(StringUtils.cleanPath(detachedSignature.getDetachedSignatureName()))
                .contentType(contentType)
                .size(file.length())
                .tempFileLocation(tempFile)
                .description("Business document detached signature")
                .build();
        } catch (Exception e) {
            deleteQuietly(tempFile, e);
            throw new ConnectorInternalServerException(
                "Unable to read the business document detached signature", e);
        }
    }

    private FileUploadCommand toFileUploadCommand(
        DomibusConnectorMessageContentType businessContent) {
        Path tempFile = null;

        try {
            var xmlContent = businessContent.getXmlContent();
            tempFile = attachmentHelpers.sourceToTempFile(xmlContent);
            var filename = businessContentFileName(
                ConnectorSOAPMessageAttachmentHelpers.getSourceFileName(xmlContent)
            );
            var file = tempFile.toFile();

            return FileUploadCommand
                .builder()
                .filename(filename)
                .contentType(MediaType.APPLICATION_XML_VALUE)
                .size(file.length())
                .tempFileLocation(tempFile)
                .description("Registered business content")
                .build();
        } catch (Exception e) {
            deleteQuietly(tempFile, e);
            throw new ConnectorInternalServerException("Unable to read the business content", e);
        }
    }

    /**
     * Writes each attachment to a temp file. When one of them cannot be read, the files of the
     * previous ones are deleted: the caller only cleans up the commands it received.
     */
    private List<FileUploadCommand> toFileUploadCommands(
        List<DomibusConnectorMessageAttachmentType> attachments) {
        var commands = new ArrayList<FileUploadCommand>();

        try {
            for (var attachment : attachments) {
                commands.add(toAttachmentUploadCommand(attachment));
            }
        } catch (RuntimeException e) {
            commands.forEach(FileUploadCommand::cleanup);
            throw e;
        }

        return commands;
    }

    private FileUploadCommand toAttachmentUploadCommand(
        DomibusConnectorMessageAttachmentType attachment) {
        Path tempFile = null;

        try {
            tempFile = attachmentHelpers.dataHandlerToTempFile(attachment.getAttachment());

            return FileUploadCommand
                .builder()
                .filename(StringUtils.cleanPath(attachment.getName()))
                .contentType(attachment.getMimeType())
                .size(tempFile.toFile().length())
                .tempFileLocation(tempFile)
                .description("Registered attachment")
                .build();
        } catch (Exception e) {
            deleteQuietly(tempFile, e);
            throw new ConnectorInternalServerException("Unable to read the attachment", e);
        }
    }

    /**
     * Deletes a temp file whose upload command could not be built. A file which cannot be deleted
     * is added to the suppressed exceptions to the failure, which it must not hide.
     */
    private void deleteQuietly(Path tempFile, Exception failure) {
        if (tempFile == null) {
            return;
        }

        try {
            Files.deleteIfExists(tempFile);
        } catch (IOException e) {
            failure.addSuppressed(e);
        }
    }

    /**
     * Resolves the content type of the business document, which has no field of its own for it in
     * the request. The content is the authority: it cannot be wrong. When it does not tell, the
     * type the backend declared for the attachment part is used, if it is a specific one.
     */
    private String getContentType(Path tempFile, DataHandler declared) throws IOException {
        var detected = tika.detect(tempFile);

        if (StringUtils.hasText(detected)
            && !MediaType.APPLICATION_OCTET_STREAM_VALUE.equals(detected)) {
            return detected;
        }

        var declaredType = declared == null ? null : declared.getContentType();
        if (StringUtils.hasText(declaredType)) {
            var type = declaredType.split(";")[0].trim().toLowerCase(Locale.ROOT);

            if (!type.isEmpty() && !MediaType.APPLICATION_OCTET_STREAM_VALUE.equals(type)) {
                return type;
            }
        }

        return MediaType.APPLICATION_OCTET_STREAM_VALUE;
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

    /**
     * The identifiers of the files of a submitted message, once uploaded.
     *
     * @param attachments       the identifiers of the attachments
     * @param businessContent   the identifier of the business content (XML)
     * @param businessDocument  the identifier of the business document, or {@code null} if the
     *                          message has none
     * @param detachedSignature the identifier of the detached signature, or {@code null} if the
     *                          document has none
     */
    private record UploadedFiles(
        List<String> attachments,
        String businessContent,
        String businessDocument,
        String detachedSignature
    ) {
    }
}
