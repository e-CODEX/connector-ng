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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.stream.Stream;
import javax.sql.DataSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.health.contributor.Status;
import org.springframework.boot.jdbc.metadata.DataSourcePoolMetadata;
import org.springframework.boot.jdbc.metadata.DataSourcePoolMetadataProvider;

@DisplayName("ConnectorDatabasePoolHealthIndicator")
class ConnectorDatabasePoolHealthIndicatorTest {
    private final DataSource dataSource = mock(DataSource.class);

    @SuppressWarnings("unchecked")
    private ConnectorDatabasePoolHealthIndicator indicatorWith(
        DataSourcePoolMetadataProvider... providers) {
        ObjectProvider<DataSourcePoolMetadataProvider> objectProvider = mock(ObjectProvider.class);
        when(objectProvider.orderedStream()).thenAnswer(invocation -> Stream.of(providers));

        return new ConnectorDatabasePoolHealthIndicator(dataSource, objectProvider);
    }

    private DataSourcePoolMetadataProvider providerOf(DataSourcePoolMetadata metadata) {
        var provider = mock(DataSourcePoolMetadataProvider.class);
        when(provider.getDataSourcePoolMetadata(dataSource)).thenReturn(metadata);

        return provider;
    }

    @Test
    void should_report_the_usage_of_the_pool() {
        var metadata = mock(DataSourcePoolMetadata.class);
        when(metadata.getActive()).thenReturn(30);
        when(metadata.getMax()).thenReturn(100);
        when(metadata.getMin()).thenReturn(1);
        when(metadata.getUsage()).thenReturn(0.3f);

        var health = indicatorWith(providerOf(metadata)).health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails())
            .containsEntry("active", 30)
            .containsEntry("max", 100)
            .containsEntry("min", 1)
            .containsEntry("usage", 0.3f);
    }

    @Test
    void should_stay_up_when_the_pool_is_full() {
        var metadata = mock(DataSourcePoolMetadata.class);
        when(metadata.getActive()).thenReturn(100);
        when(metadata.getMax()).thenReturn(100);
        when(metadata.getUsage()).thenReturn(1f);

        var health = indicatorWith(providerOf(metadata)).health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
    }

    @Test
    void should_leave_out_the_values_the_pool_does_not_give() {
        var metadata = mock(DataSourcePoolMetadata.class);
        // a mock gives 0 for a number, a pool which does not know a value gives null
        when(metadata.getActive()).thenReturn(null);
        when(metadata.getMax()).thenReturn(100);
        when(metadata.getMin()).thenReturn(null);
        when(metadata.getUsage()).thenReturn(null);

        var health = indicatorWith(providerOf(metadata)).health();

        assertThat(health.getDetails()).containsOnlyKeys("max");
    }

    @Test
    void should_use_the_first_provider_which_knows_the_pool() {
        var metadata = mock(DataSourcePoolMetadata.class);
        when(metadata.getMax()).thenReturn(60);

        var health = indicatorWith(providerOf(null), providerOf(metadata)).health();

        assertThat(health.getDetails()).containsEntry("max", 60);
    }

    @Test
    void should_be_unknown_when_no_provider_knows_the_pool() {
        var health = indicatorWith(providerOf(null)).health();

        assertThat(health.getStatus()).isEqualTo(Status.UNKNOWN);
        assertThat(health.getDetails()).containsKey("reason");
    }
}
