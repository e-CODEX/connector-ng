/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.api.queue;

import eu.ecodex.connector.application.port.query.queue.ConnectorQueueStats;
import java.util.List;

/**
 * Use case for retrieving the statistics of the JMS queues managed by the connector.
 */
public interface ConnectorRetrieveQueuesStats {
    /**
     * Retrieves the current statistics of all monitored queues.
     *
     * @return a list of {@link ConnectorQueueStats} objects, one per queue; never {@code null}
     */
    List<ConnectorQueueStats> execute();
}
