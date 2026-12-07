/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.query.paging;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ConnectorPageResult")
class ConnectorPageResultTest {
    @Test
    void should_hold_the_page_and_its_totals() {
        var result = ConnectorPageResult.of(List.of("a", "b"), 2, 5, 3);

        assertThat(result.content()).containsExactly("a", "b");
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.totalElements()).isEqualTo(5);
        assertThat(result.totalPages()).isEqualTo(3);
    }

    @Test
    void should_be_equal_to_a_result_with_the_same_values() {
        assertThat(ConnectorPageResult.of(List.of(1), 1, 1, 1))
            .isEqualTo(ConnectorPageResult.builder()
                                          .content(List.of(1))
                                          .size(1)
                                          .totalElements(1)
                                          .totalPages(1)
                                          .build());
    }
}
