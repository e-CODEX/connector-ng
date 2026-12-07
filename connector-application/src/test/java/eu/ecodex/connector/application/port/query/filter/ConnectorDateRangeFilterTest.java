/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.query.filter;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ConnectorDateRangeFilter")
class ConnectorDateRangeFilterTest {
    private static final Instant FROM = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2026-02-01T00:00:00Z");

    @Test
    void should_hold_both_bounds() {
        var filter = ConnectorDateRangeFilter.of(FROM, TO);

        assertThat(filter.from()).isEqualTo(FROM);
        assertThat(filter.to()).isEqualTo(TO);
    }

    @Test
    void should_accept_an_open_range() {
        assertThat(ConnectorDateRangeFilter.of(FROM, null).to()).isNull();
        assertThat(ConnectorDateRangeFilter.of(null, TO).from()).isNull();
    }
}
