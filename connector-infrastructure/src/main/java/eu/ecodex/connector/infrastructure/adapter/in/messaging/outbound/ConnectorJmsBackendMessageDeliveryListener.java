/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.messaging.outbound;

import eu.ecodex.connector.application.port.api.message.outbound.ConnectorOutboundEvidenceMessageCommand;
import eu.ecodex.connector.application.port.api.message.outbound.ConnectorOutboundEvidenceMessageReceiver;
import eu.ecodex.connector.application.port.api.transport.ConnectorRegisterMessageTransportStep;
import eu.ecodex.connector.application.port.spi.ConnectorTestMessageConfigurationProvider;
import eu.ecodex.connector.application.port.spi.link.ConnectorLinkPartnerProvider;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageEvidenceRepository;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageRepository;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageTransportStepRepository;
import eu.ecodex.connector.domain.ConnectorDefaults;
import eu.ecodex.connector.domain.model.link.ConnectorLinkMode;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartner;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartnerName;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessageStatus;
import eu.ecodex.connector.domain.model.message.ConnectorEvidenceMessage;
import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorEvidenceType;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus;
import eu.ecodex.connector.infrastructure.adapter.in.ConnectorEventHandler;
import eu.ecodex.connector.infrastructure.adapter.out.soap.ConnectorBackendDeliveryServiceClient;
import eu.ecodex.connector.infrastructure.helper.LegacyMessageHelper;
import jakarta.annotation.Nullable;
import java.util.Objects;
import java.util.UUID;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * JMS listener responsible for handling message submission to the backend.
 */
@Slf4j
@Component
@Transactional
public class ConnectorJmsBackendMessageDeliveryListener
    implements ConnectorEventHandler<ConnectorMessage> {
    private final ConnectorRegisterMessageTransportStep registerMessageTransportStep;
    private final ConnectorMessageTransportStepRepository transportStepRepository;
    private final ConnectorMessageRepository messageRepository;
    private final ConnectorMessageEvidenceRepository messageEvidenceRepository;
    private final ConnectorBackendDeliveryServiceClient backendDeliveryServiceClient;
    private final ConnectorLinkPartnerProvider linkPartnerProvider;
    private final LegacyMessageHelper legacyMessageHelper;
    private final ConnectorOutboundEvidenceMessageReceiver outboundEvidenceMessageReceiver;
    private final ConnectorTestMessageConfigurationProvider testMessageConfigurationProvider;

    @Value("${connector.message-processing.auto-trigger-delivery-evidences:false}")
    private boolean autoTriggerDeliveryEvidences;

    /**
     * Constructs a new instance of the {@code ConnectorBackendMessageDeliveryListener} class.
     *
     * @param registerMessageTransportStep     Represents the transport step responsible for
     *                                         processing and executing message delivery within the
     *                                         connector registration process.
     * @param transportStepRepository          Repository used to lock the transport step of the
     *                                         message while it is delivered.
     * @param messageRepository                Repository for handling the persistence and retrieval
     *                                         of connector messages.
     * @param messageEvidenceRepository        Repository for handling the persistence and retrieval
     *                                         of connector evidences.
     * @param backendDeliveryServiceClient     Client for interacting with backend services required
     *                                         for message delivery.
     * @param linkPartnerProvider              Repository for managing link partners associated with
     *                                         connector
     * @param legacyMessageHelper              Helper for handling legacy messages.
     * @param outboundEvidenceMessageReceiver  Service for processing outbound evidence messages.
     * @param testMessageConfigurationProvider Provider of the configuration of the
     *                                         Connector2Connector test messages, by which a message
     *                                         is recognised as a test message.
     */
    public ConnectorJmsBackendMessageDeliveryListener(
        ConnectorRegisterMessageTransportStep registerMessageTransportStep,
        ConnectorMessageTransportStepRepository transportStepRepository,
        ConnectorMessageRepository messageRepository,
        ConnectorMessageEvidenceRepository messageEvidenceRepository,
        ConnectorBackendDeliveryServiceClient backendDeliveryServiceClient,
        ConnectorLinkPartnerProvider linkPartnerProvider,
        LegacyMessageHelper legacyMessageHelper,
        ConnectorOutboundEvidenceMessageReceiver outboundEvidenceMessageReceiver,
        ConnectorTestMessageConfigurationProvider testMessageConfigurationProvider) {
        this.registerMessageTransportStep = registerMessageTransportStep;
        this.transportStepRepository = transportStepRepository;
        this.messageRepository = messageRepository;
        this.messageEvidenceRepository = messageEvidenceRepository;
        this.backendDeliveryServiceClient = backendDeliveryServiceClient;
        this.linkPartnerProvider = linkPartnerProvider;
        this.legacyMessageHelper = legacyMessageHelper;
        this.outboundEvidenceMessageReceiver = outboundEvidenceMessageReceiver;
        this.testMessageConfigurationProvider = testMessageConfigurationProvider;
    }

    @Override
    @JmsListener(destination = "${connector.queues.backend-delivery-queue}")
    public void handle(@NonNull ConnectorMessage message) {
        validate(message);

        var linkPartner = findLinkPartner(message.backendName());

        if (isTestMessage(message, linkPartner)) {
            processTestMessage(message);
        } else if (linkPartner.senderMode() == ConnectorLinkMode.PUSH) {
            submitToBackend(message);
        } else {
            makeReadyForPull(message);
        }
    }

    private void validate(ConnectorMessage message) {
        if (!(message instanceof ConnectorBusinessMessage)
            && !(message instanceof ConnectorEvidenceMessage)) {
            throw unsupportedMessageType(message);
        }
    }

    private IllegalStateException unsupportedMessageType(ConnectorMessage message) {
        return new IllegalStateException(
            "Received message [%s] is neither evidence nor a business message : [%s]"
                .formatted(message.identifier(), message.getClass().getName())
        );
    }

    private ConnectorLinkPartner findLinkPartner(String backendName) {
        var partnerName = ConnectorLinkPartnerName.builder().name(backendName).build();
        var linkPartner = linkPartnerProvider.findByName(partnerName);

        if (linkPartner == null) {
            throw new IllegalStateException("Link partner %s not found".formatted(partnerName));
        }

        return linkPartner;
    }

    /**
     * Tells whether the message is a Connector2Connector test message: it is routed to the test
     * backend, or it has the service and the action of the test messages, as configured.
     */
    private boolean isTestMessage(ConnectorMessage message, ConnectorLinkPartner linkPartner) {
        return ConnectorDefaults.DEFAULT_TEST_BACKEND_NAME.equals(linkPartner.name().name())
            || hasTestMessageServiceAndAction(message);
    }

    private boolean hasTestMessageServiceAndAction(ConnectorMessage message) {
        var configuration = testMessageConfigurationProvider.getConfig();

        if (!configuration.enabled()) {
            return false;
        }

        var service = message.as4Properties().service();
        var action = message.as4Properties().action();
        var testService = configuration.service();

        return Objects.equals(service.name(), testService.name())
            && Objects.equals(service.type(), testService.type())
            && Objects.equals(action.name(), configuration.action());
    }

    private void makeReadyForPull(ConnectorMessage message) {
        registerMessageTransportStep.execute(
            message,
            ConnectorMessageTransportStatus.READY_FOR_PULL
        );
        log.info("Message [{}] is ready for pull", message.identifier());
    }

    private void submitToBackend(@NonNull ConnectorMessage message) {
        var identifier = message.identifier();

        if (isAlreadyHandedOver(identifier)) {
            return;
        }

        log.info("Submitting message [{}] to the backend system", identifier);

        DeliveryOutcome outcome;
        try {
            outcome = deliver(message);
        } catch (Exception e) {
            log.error("Failed to deliver message [{}] to the backend system", identifier, e);
            registerMessageTransportStep.execute(message, ConnectorMessageTransportStatus.FAILED);
            return;
        }

        if (!outcome.accepted()) {
            handleRejection(message, outcome.resultMessage());
            return;
        }

        markAsDelivered(message, outcome.backendIdentifier(), autoTriggerDeliveryEvidences);
        log.info("Message [{}] delivered to the backend system", identifier);
    }

    /**
     * Tells whether the backend already has the message, which happens when it was queued more than
     * once, for example by two retries of the same transport step.
     *
     * <p>The transport step is locked until the end of the transaction, so a second copy of the
     * message waits for the delivery of the first and then sees its result, instead of delivering
     * the message to the backend a second time.
     */
    private boolean isAlreadyHandedOver(String identifier) {
        var transportStep =
            transportStepRepository.findByTransportedMessageIdentifierForUpdate(identifier);

        if (transportStep == null) {
            return false;
        }

        var status = transportStep.status();
        if (status == ConnectorMessageTransportStatus.DELIVERED
            || status == ConnectorMessageTransportStatus.PULLED) {
            log.info(
                "Message [{}] is not submitted to the backend again: its transport step is [{}]",
                identifier, status
            );
            return true;
        }
        return false;
    }

    private DeliveryOutcome deliver(ConnectorMessage message) {
        var deliveryWebService = backendDeliveryServiceClient.createClient(message.backendName());
        var backendMessage = legacyMessageHelper.convertMessage(message);
        var acknowledgment = deliveryWebService.deliverMessage(backendMessage);

        return new DeliveryOutcome(
            acknowledgment.isResult(),
            acknowledgment.getMessageId(),
            acknowledgment.getResultMessage()
        );
    }

    private void markAsDelivered(
        ConnectorMessage message,
        @Nullable String backendIdentifier,
        boolean triggerDeliveryEvidence) {
        switch (message) {
            case ConnectorBusinessMessage businessMessage ->
                markBusinessMessageAsDelivered(
                    businessMessage, backendIdentifier, triggerDeliveryEvidence
                );
            case ConnectorEvidenceMessage evidenceMessage ->
                markEvidenceMessageAsDelivered(evidenceMessage);
            default -> throw unsupportedMessageType(message);
        }

        var transportStep = registerMessageTransportStep.execute(
            message, ConnectorMessageTransportStatus.DELIVERED
        );

        // the identifier the backend gave to the message is the remote identifier of the step
        if (StringUtils.hasText(backendIdentifier)
            && !StringUtils.hasText(transportStep.remoteSystemIdentifier())) {
            transportStepRepository.updateRemoteSystemIdentifier(
                transportStep.identifier(), backendIdentifier
            );
        }
    }

    private void markBusinessMessageAsDelivered(
        ConnectorBusinessMessage message,
        @Nullable String backendIdentifier,
        boolean triggerDeliveryEvidence) {
        var identifier = message.identifier();

        if (triggerDeliveryEvidence) {
            triggerDeliveryConfirmation(
                message.as4Properties().ebmsMessageIdentifier(),
                message.backendName()
            );
        }

        messageRepository.setDeliveredToLinkPartnerAt(identifier);
        messageRepository.updateStatus(identifier, ConnectorBusinessMessageStatus.DELIVERED);

        if (backendIdentifier != null) {
            messageRepository.updateBackendIdentifier(identifier, backendIdentifier);
        }

        // a business message has at least one transported evidence
        var transportedEvidences = message.transportedEvidences();

        if (transportedEvidences != null && !transportedEvidences.isEmpty()) {
            transportedEvidences.forEach(
                evidence -> {
                    if (evidence.uuid() == null) {
                        throw new IllegalStateException(
                            "The evidence message contains no transported evidence");
                    }
                    messageEvidenceRepository.setDeliveredToLinkPartnerAt(evidence.uuid());
                }
            );
        }
    }

    private void markEvidenceMessageAsDelivered(ConnectorEvidenceMessage message) {
        var transportedEvidences = message.transportedEvidences();

        if (transportedEvidences.isEmpty()) {
            throw new IllegalStateException(
                "The evidence message contains no transported evidence"
            );
        }

        var evidenceUuid = transportedEvidences.getFirst().uuid();

        if (evidenceUuid == null) {
            throw new IllegalStateException(
                "The evidence message contains no transported evidence"
            );
        }

        messageEvidenceRepository.setDeliveredToLinkPartnerAt(evidenceUuid);
    }

    private void handleRejection(ConnectorMessage message, String reason) {
        var identifier = message.identifier();
        log.error(
            "Backend system rejected message [{}]: [{}]",
            identifier,
            reason
        );
        if (message instanceof ConnectorBusinessMessage) {
            // TODO: if message is a business message and state is failed
            // trigger NON_DELIVERY
            messageRepository.setAsRejected(identifier);
        }
        registerMessageTransportStep.execute(message, ConnectorMessageTransportStatus.FAILED);
    }

    /**
     * Processes a test message, which does not leave the connector: it is marked as delivered
     * without being sent anywhere. As no backend will confirm its delivery, the delivery evidence
     * of a business message is triggered, whether the delivery evidences are triggered
     * automatically or not.
     */
    private void processTestMessage(@NonNull ConnectorMessage message) {
        var identifier = message.identifier();
        log.info("Processing test message [{}]", identifier);
        markAsDelivered(message, UUID.randomUUID().toString(), true);
        log.info("Test message [{}] marked as delivered", message);
    }

    private void triggerDeliveryConfirmation(
        String ebmsMessageIdentifier,
        String backendClientName) {

        var message = ConnectorOutboundEvidenceMessageCommand
            .builder()
            .evidenceType(ConnectorEvidenceType.DELIVERY)
            .referenceToMessageIdentifier(ebmsMessageIdentifier)
            .backendName(backendClientName)
            .build();

        outboundEvidenceMessageReceiver.execute(message);
    }

    private record DeliveryOutcome(
        boolean accepted,
        @Nullable String backendIdentifier,
        @Nullable String resultMessage
    ) {
    }
}
