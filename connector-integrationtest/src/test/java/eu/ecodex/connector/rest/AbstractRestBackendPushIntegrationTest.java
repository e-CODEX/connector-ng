/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest;

import eu.ecodex.connector.AbstractJmsIntegrationTest;
import eu.ecodex.connector.ConnectorBffContainer;
import eu.ecodex.connector.domain.model.link.ConnectorBackendSubmissionMethod;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Like {@link AbstractJmsIntegrationTest}, but the backend {@code backend_alice} is pushed to
 * instead of being polled: the connector delivers its messages to the backend for frontend, which
 * runs in a container shared by the tests of the run (see
 * {@code application-backend-push.properties}).
 */
@ActiveProfiles("backend-push")
public abstract class AbstractRestBackendPushIntegrationTest extends AbstractJmsIntegrationTest {
    /**
     * The backend which receives what the connector pushes.
     */
    protected static final ConnectorBffContainer BACKEND = new ConnectorBffContainer(
        ConnectorBackendSubmissionMethod.REST);

    @DynamicPropertySource
    static void registerBackend(DynamicPropertyRegistry registry) {
        if (!BACKEND.isRunning()) {
            BACKEND.start();
        }
        registry.add("connector.test.backend-push-address", BACKEND::getDeliveryAddress);
        registry.add("connector.test.backend-submission-method", BACKEND::getSubmissionMethod);
    }
}
