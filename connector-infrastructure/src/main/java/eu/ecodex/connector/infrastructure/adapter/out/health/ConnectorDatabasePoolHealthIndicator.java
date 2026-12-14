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

import java.util.Objects;
import java.util.function.Function;
import javax.sql.DataSource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.health.contributor.AbstractHealthIndicator;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.jdbc.metadata.DataSourcePoolMetadata;
import org.springframework.boot.jdbc.metadata.DataSourcePoolMetadataProvider;
import org.springframework.stereotype.Component;

/**
 * Reports how many connections of the database pool are in use.
 *
 * <p>It is the {@code databasePool} component of the health endpoint. It tells how full the pool
 * is, to size it: it never reports the application as down, as a full pool is a load level and not
 * a failure. It is left out of the readiness group for the same reason.
 */
@Component("databasePoolHealthIndicator")
public class ConnectorDatabasePoolHealthIndicator extends AbstractHealthIndicator {
    private final DataSource dataSource;
    private final ObjectProvider<DataSourcePoolMetadataProvider> metadataProviders;

    /**
     * Creates the indicator.
     *
     * @param dataSource        the data source of the application
     * @param metadataProviders the providers of the metadata of the connection pools
     */
    public ConnectorDatabasePoolHealthIndicator(
        DataSource dataSource,
        ObjectProvider<DataSourcePoolMetadataProvider> metadataProviders) {
        super("Database pool health check failed");
        this.dataSource = dataSource;
        this.metadataProviders = metadataProviders;
    }

    @Override
    protected void doHealthCheck(Health.Builder builder) {
        var metadata = metadataProviders
            .orderedStream()
            .map(provider -> provider.getDataSourcePoolMetadata(dataSource))
            .filter(Objects::nonNull)
            .findFirst();

        if (metadata.isEmpty()) {
            builder.unknown()
                   .withDetail("reason", "The connection pool exposes no metadata")
                   .withDetail("dataSource", dataSource.getClass().getName());
            return;
        }

        builder.up();
        detail(builder, "active", metadata.get(), DataSourcePoolMetadata::getActive);
        detail(builder, "max", metadata.get(), DataSourcePoolMetadata::getMax);
        detail(builder, "min", metadata.get(), DataSourcePoolMetadata::getMin);
        detail(builder, "usage", metadata.get(), DataSourcePoolMetadata::getUsage);
    }

    private static void detail(
        Health.Builder builder,
        String name,
        DataSourcePoolMetadata metadata,
        Function<DataSourcePoolMetadata, Object> reader) {
        var value = reader.apply(metadata);

        if (value != null) {
            builder.withDetail(name, value);
        }
    }
}
