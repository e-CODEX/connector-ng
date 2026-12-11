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

import eu.ecodex.connector.domain.model.link.ConnectorBackendSubmissionMethod;
import java.time.Duration;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;

/**
 * The backend for frontend of the admin console, which plays a backend that the connector pushes
 * its messages to: it publishes the delivery web service of a backend, secured with the keys of
 * {@code alice} and of the connector that it embeds, which are the ones of the tests.
 *
 * <p>The image is the one of the development registry, so it has to be pulled with an account
 * which can read it.
 */
public final class ConnectorBffContainer extends GenericContainer<ConnectorBffContainer> {
    private static final DockerImageName IMAGE =
        DockerImageName.parse("scm.ecodex.eu/docker-dev-all/connector-bff:edge");
    // DockerImageName.parse("docker.io/library/connector-ff:edge");
    private static final int PORT = 4000;
    private final ConnectorBackendSubmissionMethod submissionMethod;

    /**
     * Creates the container, which is not started.
     */
    public ConnectorBffContainer(ConnectorBackendSubmissionMethod submissionMethod) {
        super(IMAGE);
        withExposedPorts(PORT);
        withEnv("BFF_KEY_ALIAS", "alice");
        withEnv("BFF_ENCRYPT_ALIAS", "connector_blue");
        withEnv("TEMP_DIR_LOCATION", "/tmp");
        waitingFor(Wait.forLogMessage(".*Started ConnectorFrontServeApplication.*", 1));
        withStartupTimeout(Duration.ofMinutes(2));
        this.submissionMethod = submissionMethod;
    }

    /**
     * Returns the address of the delivery web service, as the connector reaches it.
     *
     * @return the address to push the messages to
     */
    public String getDeliveryAddress() {
        if (ConnectorBackendSubmissionMethod.REST.equals(submissionMethod)) {
            return "http://%s:%d/api/v1/messages/delivery"
                .formatted(getHost(), getMappedPort(PORT));
        }
        return "http://%s:%d/services/domibusConnectorDeliveryWebservice"
            .formatted(getHost(), getMappedPort(PORT));
    }

    public ConnectorBackendSubmissionMethod getSubmissionMethod() {
        return submissionMethod;
    }
}
