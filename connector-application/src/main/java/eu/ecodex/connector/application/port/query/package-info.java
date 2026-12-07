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
 * Query models shared by the inbound and outbound ports: the paging envelope, the filters with
 * which a use case lists data, and the read models it returns.
 *
 * <p>They describe how data is asked for and returned, not the business state itself, so they
 * belong to the application layer rather than the domain.
 */
package eu.ecodex.connector.application.port.query;
