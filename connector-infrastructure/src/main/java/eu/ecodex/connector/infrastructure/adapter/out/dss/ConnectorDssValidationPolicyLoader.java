/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.dss;

import eu.europa.esig.dss.policy.ValidationPolicy;
import eu.europa.esig.dss.policy.ValidationPolicyFacade;
import jakarta.xml.bind.JAXBException;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.xml.stream.XMLStreamException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.xml.sax.SAXException;

/**
 * Loads the validation policy (the constraints XML) used to validate signatures.
 *
 * <p>The policy is parsed once for each resource and shared: it is read-only, and parsing it for
 * each document would open the resource and parse the XML every time. A policy changed on the disk
 * is used after a restart.
 */
@Slf4j
@Component
public class ConnectorDssValidationPolicyLoader {
    private final Map<Resource, ValidationPolicy> policies = new ConcurrentHashMap<>();

    /**
     * Returns the policy defined by a constraints XML resource.
     *
     * @param constraintsXml the resource holding the constraints, or {@code null} to use the
     *                       default policy of DSS
     *
     * @return the policy, or {@code null} when no resource is given
     *
     * @throws IllegalStateException if the resource cannot be read or is not a valid policy
     */
    public ValidationPolicy load(Resource constraintsXml) {
        if (constraintsXml == null) {
            return null;
        }

        return policies.computeIfAbsent(
            constraintsXml, resource -> {
                var description = resource.getDescription();
                log.debug("Loading the signature validation constraints [{}]", description);

                try (var stream = resource.getInputStream()) {
                    return ValidationPolicyFacade.newFacade().getValidationPolicy(stream);
                } catch (IOException | JAXBException | XMLStreamException | SAXException e) {
                    throw new IllegalStateException(
                        "Cannot open signature validation constraints [%s]".formatted(description),
                        e
                    );
                }
            }
        );
    }
}
