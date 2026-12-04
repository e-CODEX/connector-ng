/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector;

import org.springframework.test.context.ActiveProfiles;

/**
 * Like {@link AbstractJmsIntegrationTest}, with the backend {@code backend_alice} polled by the
 * tests: the messages for the backend wait to be pulled, as no backend listens on the address it
 * would be pushed to (see {@code application-backend-pull.properties}).
 */
@ActiveProfiles("backend-pull")
public abstract class AbstractBackendPullIntegrationTest extends AbstractJmsIntegrationTest {
}
