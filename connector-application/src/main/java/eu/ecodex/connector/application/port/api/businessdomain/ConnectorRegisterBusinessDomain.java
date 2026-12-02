/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.api.businessdomain;

import eu.ecodex.connector.application.exception.businessdomain.ConnectorBusinessDomainAlreadyExistsException;
import eu.ecodex.connector.domain.model.businessdomain.ConnectorBusinessDomain;
import org.jspecify.annotations.NonNull;

/**
 * Use case for registering a new {@link ConnectorBusinessDomain} in the system.
 */
public interface ConnectorRegisterBusinessDomain {
    /**
     * Registers a new {@link ConnectorBusinessDomain}.
     *
     * @param businessDomain the business domain to register (must not be null)
     *
     * @return the registered {@link ConnectorBusinessDomain}, as persisted
     *
     * @throws ConnectorBusinessDomainAlreadyExistsException if the business domain already exists
     */
    ConnectorBusinessDomain execute(@NonNull ConnectorBusinessDomain businessDomain);
}
