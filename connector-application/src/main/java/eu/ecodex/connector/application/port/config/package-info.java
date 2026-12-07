/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

/**
 * Configuration models that the application reads through its configuration provider ports: how
 * messages are processed and routed, and how the Connector2Connector test messages are sent.
 *
 * <p>They describe how the connector is set up, not the business state, so they belong to the
 * application layer rather than the domain.
 */
package eu.ecodex.connector.application.port.config;
