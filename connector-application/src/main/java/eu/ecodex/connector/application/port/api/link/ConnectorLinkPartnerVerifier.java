/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.api.link;

import eu.ecodex.connector.application.exception.linkpartner.ConnectorLinkPartnerSubmissionException;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartner;
import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import jakarta.annotation.Nonnull;

/**
 * Verifies connector messages in the context of a {@link ConnectorLinkPartner}.
 *
 * <p>Implementations are responsible for validating that a message originates from a trusted
 * partner and complies with the partner-specific configuration requirements.
 */
public interface ConnectorLinkPartnerVerifier {
    /**
     * Verifies that the given message originates from a trusted link partner and complies with that
     * partner's configuration.
     *
     * <p>The method returns normally if the verification succeeds. If it fails, the failure is
     * reported by an exception.
     *
     * @param message the connector message to verify (must not be null)
     *
     * @throws ConnectorLinkPartnerSubmissionException if the link partner does not exist or does
     *                                                 not match the direction of the message
     */
    void verify(@Nonnull ConnectorMessage message);
}
