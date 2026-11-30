/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web;

import java.security.Principal;
import lombok.NonNull;

/**
 * Principal of a backend that authenticated on the REST API with its API key.
 *
 * @param name the name of the backend link partner owning the API key
 */
public record ConnectorBackendClientPrincipal(@NonNull String name) implements Principal {
    /**
     * Role granted to an authenticated backend, without the {@code ROLE_} prefix.
     */
    public static final String ROLE = "BACKEND_CLIENT";

    @Override
    public String getName() {
        return name;
    }
}
