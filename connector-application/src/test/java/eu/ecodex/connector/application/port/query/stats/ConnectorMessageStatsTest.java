/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.query.stats;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ConnectorMessageStats")
class ConnectorMessageStatsTest {
    @Test
    void should_have_only_zero_counts_when_empty() {
        var stats = ConnectorMessageStats.ofZero();

        var zero = new ConnectorMessageStatsItem(0, 0, 0, 0);
        assertThat(stats.all()).isEqualTo(zero);
        assertThat(stats.outbound()).isEqualTo(zero);
        assertThat(stats.inbound()).isEqualTo(zero);
    }

    @Test
    void should_keep_the_counts_of_each_item() {
        var item = ConnectorMessageStatsItem.builder()
                                            .total(10)
                                            .delivered(6)
                                            .rejected(1)
                                            .pending(3)
                                            .build();

        assertThat(item.total()).isEqualTo(10);
        assertThat(item.delivered()).isEqualTo(6);
        assertThat(item.rejected()).isEqualTo(1);
        assertThat(item.pending()).isEqualTo(3);
    }
}
