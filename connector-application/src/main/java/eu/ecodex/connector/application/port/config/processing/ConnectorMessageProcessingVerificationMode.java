/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.config.processing;

/**
 * Verification mode applied when processing a connector message.
 *
 * <p>The mode controls how strictly the message is validated while it is being processed.
 */
public enum ConnectorMessageProcessingVerificationMode {
    /**
     * The message is being created; verifications specific to creation are applied.
     */
    CREATE,

    /**
     * Verifications are applied with tolerance; non-critical inconsistencies are accepted.
     */
    RELAXED,

    /**
     * All verifications are applied; any inconsistency causes the processing to be rejected.
     */
    STRICT
}
