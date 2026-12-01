/*
 * Copyright 2025 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.domain.model.message.transport;

import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import eu.ecodex.connector.domain.model.message.ConnectorMessageDirection;
import jakarta.annotation.Nonnull;
import java.io.Serializable;
import java.time.Instant;
import java.util.Set;
import lombok.Builder;
import org.apache.commons.lang3.StringUtils;

/**
 * Represents a single transport step within the connector message delivery process.
 *
 * <p>This record encapsulates all relevant information about a specific step,
 * including its identifier, associated link partner, message details, status information, and
 * timestamps for auditing and state tracking purposes.
 *
 * <p>The transport step provides a structured representation of progress and
 * status changes in the message transport lifecycle.
 *
 * @param identifier                   A unique identifier representing this transport step.
 * @param remoteSystemIdentifier       The identifier of the remote system involved in this
 *                                     transport: the EBMS identifier of a message sent to the
 *                                     gateway, or the identifier given by the backend once it
 *                                     has answered.
 * @param transportedMessageIdentifier The identifier of the message being transported in this
 *                                     step.
 * @param numberOfAttempts             The count of attempts made to process this transport step.
 * @param linkPartnerName              The name of the link partner involved in this transport
 * @param transportedMessage           The {@link ConnectorMessage} instance that is being
 *                                     transported in this step.
 * @param statuses                     A priority queue of
 *                                     {@link ConnectorMessageTransportStepStatus} instances, each
 *                                     representing the status history of this step.
 * @param createdAt                    The timestamp indicating when this transport step was
 *                                     created.
 * @param updatedAt                    The timestamp representing the last time this transport step
 *                                     was updated.
 */
@Builder(toBuilder = true)
public record ConnectorMessageTransportStep(
    @Nonnull String identifier,
    String remoteSystemIdentifier,
    String transportedMessageIdentifier,
    int numberOfAttempts,
    @Nonnull String linkPartnerName,
    @Nonnull ConnectorMessage transportedMessage,
    @Nonnull ConnectorMessageTransportStatus status,
    Set<ConnectorMessageTransportStepStatus> statuses,
    Instant createdAt,
    Instant updatedAt
) implements Serializable {
    /**
     * Canonical constructor; resolves the remote system identifier from the transported message
     * when none is given, for a message sent to the gateway only, and the transported message
     * identifier when none is given.
     *
     * <p>A message sent to a backend has no remote identifier until the backend answers: the
     * identifier of the backend message of an evidence is that of the message it is about, so
     * several steps would share it. The answer of the backend sets it.
     */
    public ConnectorMessageTransportStep {
        if (StringUtils.isBlank(remoteSystemIdentifier)
            && transportedMessage.direction() == ConnectorMessageDirection.BACKEND_TO_GATEWAY) {
            remoteSystemIdentifier = transportedMessage.as4Properties().ebmsMessageIdentifier();
        }

        if (StringUtils.isBlank(transportedMessageIdentifier)) {
            transportedMessageIdentifier = transportedMessage.identifier();
        }
    }

    public boolean isRetryable() {
        return status == ConnectorMessageTransportStatus.FAILED
            || status == ConnectorMessageTransportStatus.READY_FOR_PULL;
    }

    @Override
    @Nonnull
    public String toString() {
        return String.format(
            "{identifier=%s, numberOfAttempts=%d, statues=%s, createdAt=%s, updatedAt=%s}",
            identifier, numberOfAttempts, statuses, createdAt, updatedAt
        );
    }
}
