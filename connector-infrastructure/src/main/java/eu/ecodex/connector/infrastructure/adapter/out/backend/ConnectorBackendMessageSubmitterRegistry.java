/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.backend;

import eu.ecodex.connector.application.port.spi.message.ConnectorBackendMessageSubmitter;
import eu.ecodex.connector.domain.model.link.ConnectorBackendSubmissionMethod;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartner;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.NonNull;
import org.springframework.stereotype.Component;

/**
 * Finds the {@link ConnectorBackendMessageSubmitter} to use for a backend link partner.
 */
@Component
public class ConnectorBackendMessageSubmitterRegistry {
    private final Map<ConnectorBackendSubmissionMethod, ConnectorBackendMessageSubmitter>
        submitters = new EnumMap<>(ConnectorBackendSubmissionMethod.class);

    /**
     * Constructs a new instance.
     *
     * @param availableSubmitters all the submitters of the application
     *
     * @throws IllegalStateException if two submitters implement the same submission method
     */
    public ConnectorBackendMessageSubmitterRegistry(
        List<ConnectorBackendMessageSubmitter> availableSubmitters) {
        for (var submitter : availableSubmitters) {
            var previous = submitters.put(submitter.method(), submitter);

            if (previous != null) {
                throw new IllegalStateException(
                    "Several backend message submitters for the submission method "
                        + submitter.method()
                );
            }
        }
    }

    /**
     * Returns the submitter of the submission method of the link partner, which is SOAP when the
     * partner does not set one.
     *
     * @param linkPartner the backend link partner
     *
     * @return the submitter
     *
     * @throws IllegalStateException if no submitter implements the submission method
     */
    public ConnectorBackendMessageSubmitter get(@NonNull ConnectorLinkPartner linkPartner) {
        var method = linkPartner.submissionMethod() != null
            ? linkPartner.submissionMethod()
            : ConnectorBackendSubmissionMethod.SOAP;
        var submitter = submitters.get(method);

        if (submitter == null) {
            throw new IllegalStateException(
                "No backend message submitter for the submission method %s of link partner %s"
                    .formatted(method, linkPartner.name())
            );
        }

        return submitter;
    }
}
