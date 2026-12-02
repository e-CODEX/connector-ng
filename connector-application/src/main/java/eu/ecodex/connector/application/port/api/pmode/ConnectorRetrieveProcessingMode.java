/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.api.pmode;

import eu.ecodex.connector.application.exception.pmode.ConnectorProcessingModeNotFoundException;
import eu.ecodex.connector.domain.model.pmode.ConnectorProcessingMode;
import jakarta.annotation.Nonnull;

/**
 * Use case for retrieving a {@link ConnectorProcessingMode} by its unique identifier.
 */
public interface ConnectorRetrieveProcessingMode {
    /**
     * Retrieves the {@link ConnectorProcessingMode} identified by the given UUID.
     *
     * @param uuid the unique identifier of the processing mode to retrieve (must not be null)
     *
     * @return the {@link ConnectorProcessingMode} associated with the given identifier
     *
     * @throws ConnectorProcessingModeNotFoundException if the business domain has no processing
     *                                                  mode
     */
    ConnectorProcessingMode execute(@Nonnull String uuid);
}
