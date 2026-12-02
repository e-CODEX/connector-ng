/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.exception.message;

/**
 * Thrown when the answer of a link partner about a transport step is invalid: it has no
 * identifier, it gives a status a link partner cannot give, or it reports a failure without
 * errors.
 */
public class ConnectorMessageTransportStepAnswerException
    extends ConnectorMessageTransportStepException {
    public ConnectorMessageTransportStepAnswerException(String message) {
        super(message);
    }
}
