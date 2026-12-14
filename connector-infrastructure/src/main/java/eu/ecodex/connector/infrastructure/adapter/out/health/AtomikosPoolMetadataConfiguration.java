/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.health;

import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.ImportSelector;
import org.springframework.core.type.AnnotationMetadata;

/**
 * Registers the pool metadata providers of Atomikos.
 *
 * <p>Atomikos ships them but its auto-configuration does not register them, so the pool of a data
 * source wrapped by Atomikos was reported by neither the {@code databasePool} health component nor
 * the {@code jdbc.connections} metrics.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(name = AtomikosPoolMetadataConfiguration.PROVIDERS)
@Import(AtomikosPoolMetadataConfiguration.Selector.class)
public class AtomikosPoolMetadataConfiguration {
    static final String PROVIDERS =
        "com.atomikos.spring.AtomikosDataSourcePoolMetadataProvidersConfiguration";

    /**
     * Imports the configuration of Atomikos by name, as Atomikos is only on the runtime classpath.
     */
    static class Selector implements ImportSelector {
        @Override
        public String[] selectImports(AnnotationMetadata importingClassMetadata) {
            return new String[] {PROVIDERS};
        }
    }
}
