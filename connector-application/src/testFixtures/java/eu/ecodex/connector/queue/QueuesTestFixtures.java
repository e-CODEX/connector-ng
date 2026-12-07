/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.queue;

import eu.ecodex.connector.application.port.query.queue.ConnectorMonitoredQueueCategory;
import eu.ecodex.connector.application.port.query.queue.ConnectorQueueStats;

/**
 * Builds the JMS queue data used by the tests.
 */
public final class QueuesTestFixtures {
    private QueuesTestFixtures() {
    }

    public static ConnectorQueueStats createQueueStats() {
        return ConnectorQueueStats.of(
            "connector.queues.outbound-message-staging-queue",
            "Staging area for outbound messages awaiting processing",
            0,
            1,
            ConnectorMonitoredQueueCategory.CONNECTOR
        );
    }
}
