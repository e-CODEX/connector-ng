/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.api.transport;

import jakarta.annotation.Nonnull;
import java.util.List;

/**
 * Use case for marking the pending messages of a backend as pulled.
 */
public interface ConnectorSetMessagesTransportStepToPull {
    /**
     * Sets the given transport steps of the backend to the "pulled" state, with the business
     * messages they transport.
     *
     * <p>Only the steps which belong to the backend and are still ready to be downloaded are
     * marked: an identifier of another backend, an unknown one, or a step which was pulled already
     * is ignored. A step which became ready after the backend was given its list of pending
     * messages is not in the list, and stays ready for the next request.
     *
     * @param backendName              name of the backend which pulled the messages (must not be
     *                                 null)
     * @param transportStepIdentifiers identifiers of the transport steps the backend was given
     *                                 (must not be null)
     */
    void execute(@Nonnull String backendName, @Nonnull List<String> transportStepIdentifiers);
}
