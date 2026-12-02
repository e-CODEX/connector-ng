/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.transport;

/**
 * The outcome a backend reports when it acknowledges a transport step it has pulled.
 */
public enum ConnectorMessageTransportSubmissionStatus {
    /**
     * The backend accepted the message; it then gives the identifier it assigned to it.
     */
    SUCCESS,
    /**
     * The backend could not process the message; it then gives the errors it met.
     */
    FAILURE
}
