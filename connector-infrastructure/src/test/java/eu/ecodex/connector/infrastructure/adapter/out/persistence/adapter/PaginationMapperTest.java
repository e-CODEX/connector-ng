/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter;

import static org.assertj.core.api.Assertions.assertThat;

import eu.ecodex.connector.application.port.query.paging.ConnectorPageRequest;
import eu.ecodex.connector.application.port.query.paging.ConnectorSortDirection;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@DisplayName("PaginationMapper")
class PaginationMapperTest {
    private final PaginationMapper mapper = new PaginationMapper();

    @Nested
    @DisplayName("to pageable")
    class ToPageable {
        @Test
        void should_sort_by_creation_date_descending_when_no_sort_field_is_given() {
            var request = ConnectorPageRequest.builder().page(2).size(15).build();

            var pageable = mapper.toPageable(request);

            assertThat(pageable.getPageNumber()).isEqualTo(2);
            assertThat(pageable.getPageSize()).isEqualTo(15);
            assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "createdAt"));
        }

        @Test
        void should_sort_descending_when_only_the_sort_field_is_given() {
            var request = ConnectorPageRequest.builder().page(0).size(10).sortBy("name").build();

            var pageable = mapper.toPageable(request);

            assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "name"));
        }

        @Test
        void should_use_the_requested_sort_direction() {
            var request = ConnectorPageRequest
                .builder()
                .page(0)
                .size(10)
                .sortBy("name")
                .sortDirection(ConnectorSortDirection.ASC)
                .build();

            var pageable = mapper.toPageable(request);

            assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Direction.ASC, "name"));
        }
    }

    @Nested
    @DisplayName("to page result")
    class ToPageResult {
        @Test
        void should_copy_the_content_and_the_paging_metadata() {
            var page = new PageImpl<>(List.of("a", "b"), PageRequest.of(0, 2), 5);

            var result = mapper.toPageResult(page);

            assertThat(result.content()).containsExactly("a", "b");
            assertThat(result.size()).isEqualTo(2);
            assertThat(result.totalElements()).isEqualTo(5);
            assertThat(result.totalPages()).isEqualTo(3);
        }

        @Test
        void should_map_an_empty_page() {
            var result = mapper.toPageResult(new PageImpl<String>(List.of()));

            assertThat(result.content()).isEmpty();
            assertThat(result.totalElements()).isZero();
        }
    }
}
