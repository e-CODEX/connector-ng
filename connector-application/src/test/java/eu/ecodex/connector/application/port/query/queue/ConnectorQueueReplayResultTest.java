/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.query.queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ConnectorQueueReplayResult")
class ConnectorQueueReplayResultTest {
    @Test
    void should_treat_missing_lists_as_empty() {
        var result = new ConnectorQueueReplayResult(null, null, null);

        assertThat(result.replayed()).isEmpty();
        assertThat(result.notFound()).isEmpty();
        assertThat(result.failed()).isEmpty();
    }

    @Test
    void should_keep_the_identifiers_of_each_outcome() {
        var result = new ConnectorQueueReplayResult(
            List.of("a"), List.of("b", "c"), List.of("d")
        );

        assertThat(result.replayed()).containsExactly("a");
        assertThat(result.notFound()).containsExactly("b", "c");
        assertThat(result.failed()).containsExactly("d");
    }

    @Test
    void should_not_change_when_the_given_list_changes() {
        var replayed = new ArrayList<>(List.of("a"));

        var result = new ConnectorQueueReplayResult(replayed, null, null);
        replayed.add("b");

        assertThat(result.replayed()).containsExactly("a");
        assertThatThrownBy(() -> result.replayed().add("c"))
            .isInstanceOf(UnsupportedOperationException.class);
    }
}
