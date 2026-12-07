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
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("ConnectorPageRequest")
class ConnectorPageRequestTest {
    @ParameterizedTest
    @ValueSource(ints = {0, 1, 999})
    void should_accept_any_page_number_from_zero(int page) {
        assertThatCode(() -> ConnectorPageRequest.of(page, 10)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -100})
    void should_refuse_a_negative_page(int page) {
        assertThatThrownBy(() -> ConnectorPageRequest.of(page, 10))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Page must be greater than or equal to 0");
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 50, 100})
    void should_accept_a_page_size_between_1_and_100(int size) {
        assertThat(ConnectorPageRequest.of(0, size).size()).isEqualTo(size);
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MIN_VALUE, -1, 0, 101, 1000})
    void should_refuse_a_page_size_out_of_bounds(int size) {
        assertThatThrownBy(() -> ConnectorPageRequest.of(0, size))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("size must be between 1 and 100");
    }

    @Test
    void should_sort_by_descending_order_without_a_sort_field_by_default() {
        var request = ConnectorPageRequest.of(2, 20);

        assertThat(request.page()).isEqualTo(2);
        assertThat(request.size()).isEqualTo(20);
        assertThat(request.sortBy()).isNull();
        assertThat(request.sortDirection()).isEqualTo(ConnectorSortDirection.DESC);
    }

    @Test
    void should_keep_the_requested_sort() {
        var request = ConnectorPageRequest.of(0, 10, "createdAt", ConnectorSortDirection.ASC);

        assertThat(request.sortBy()).isEqualTo("createdAt");
        assertThat(request.sortDirection()).isEqualTo(ConnectorSortDirection.ASC);
    }

    @Test
    void should_accept_a_request_without_sort_direction() {
        var request = ConnectorPageRequest.of(0, 10, "createdAt", null);

        assertThat(request.sortDirection()).isNull();
    }

    @Test
    void should_validate_the_values_set_through_the_builder() {
        assertThatThrownBy(() -> ConnectorPageRequest.builder().page(0).size(0).build())
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(ConnectorPageRequest.builder().page(1).size(5).build().page()).isEqualTo(1);
    }
}
