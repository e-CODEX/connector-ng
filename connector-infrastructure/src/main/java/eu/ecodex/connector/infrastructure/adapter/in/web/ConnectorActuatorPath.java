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

/**
 * The base path of the actuator endpoints, as {@code management.endpoints.web.base-path} sets it.
 *
 * <p>It is the prefix of every actuator endpoint, for example {@code /api/v1/actuator}. The
 * security, the CORS configuration and the documentation of the endpoints build their paths from
 * it, so that they follow it.
 */
public final class ConnectorActuatorPath {
    /**
     * The default of Spring Boot, used when the property is not set.
     */
    public static final String DEFAULT = "/actuator";

    private ConnectorActuatorPath() {
    }

    /**
     * Normalizes a base path: it starts with a slash and does not end with one.
     *
     * @param basePath the value of the property
     *
     * @return the normalized base path, for example {@code /api/v1/actuator}
     * @throws IllegalStateException if the base path is the root, as every request of the
     *                               connector would then be an actuator one
     */
    public static String normalize(String basePath) {
        var path = basePath == null ? "" : basePath.trim();

        if (!path.startsWith("/")) {
            path = "/" + path;
        }
        while (path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }

        if (path.isEmpty()) {
            throw new IllegalStateException(
                "management.endpoints.web.base-path must not be the root: the actuator endpoints "
                    + "would share their path with the whole connector"
            );
        }

        return path;
    }
}
