/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.stats;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.domain.model.filter.ConnectorDateRangeFilter;
import eu.ecodex.connector.domain.model.message.ConnectorMessageDirection;
import eu.ecodex.connector.domain.model.message.stats.ConnectorMessageStats;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.dto.ConnectorMessageReportDto;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.dto.ConnectorMessageStatsDto;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.repository.stats.ConnectorMessageStatsJpaRepository;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@SuppressWarnings("DataFlowIssue")
@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorDBMessageStatsRepository")
class ConnectorDBMessageStatsRepositoryTest {
    private static final Instant FROM = Instant.parse("2026-01-01T00:00:00Z");
    private static final Instant TO = Instant.parse("2026-12-31T23:59:59Z");
    private static final ConnectorDateRangeFilter FILTER = ConnectorDateRangeFilter.of(FROM, TO);

    @Mock
    private ConnectorMessageStatsJpaRepository jpaRepository;

    @InjectMocks
    private ConnectorDBMessageStatsRepository repository;

    @Nested
    @DisplayName("find all")
    class FindAll {
        @Test
        void should_compute_the_pending_messages_of_each_direction() {
            var dto = ConnectorMessageStatsDto
                .builder()
                .total(10).delivered(4).rejected(2)
                .backendToGateway(6).backendToGatewayDelivered(3).backendToGatewayRejected(1)
                .gatewayToBackend(4).gatewayToBackendDelivered(1).gatewayToBackendRejected(1)
                .build();
            when(jpaRepository.computeStats(FROM, TO, "domain")).thenReturn(dto);

            var stats = repository.findAll(FILTER, "domain");

            assertThat(stats.all().total()).isEqualTo(10);
            assertThat(stats.all().delivered()).isEqualTo(4);
            assertThat(stats.all().rejected()).isEqualTo(2);
            assertThat(stats.all().pending()).isEqualTo(4);
            assertThat(stats.outbound().total()).isEqualTo(6);
            assertThat(stats.outbound().pending()).isEqualTo(2);
            assertThat(stats.inbound().total()).isEqualTo(4);
            assertThat(stats.inbound().pending()).isEqualTo(2);
        }

        @Test
        void should_return_zero_stats_when_nothing_is_computed() {
            when(jpaRepository.computeStats(FROM, TO, null)).thenReturn(null);

            var stats = repository.findAll(FILTER, null);

            assertThat(stats).isEqualTo(ConnectorMessageStats.ofZero());
        }

        @Test
        void should_pass_the_date_range_and_the_business_domain() {
            when(jpaRepository.computeStats(FROM, TO, "domain")).thenReturn(null);

            repository.findAll(FILTER, "domain");

            verify(jpaRepository).computeStats(FROM, TO, "domain");
        }

        @Test
        void should_throw_when_the_date_filter_is_null() {
            assertThrows(NullPointerException.class, () -> repository.findAll(null, "domain"));
        }
    }

    @Nested
    @DisplayName("compute report")
    class ComputeReport {
        @Test
        void should_map_the_report_lines() {
            when(jpaRepository.computeReports(FROM, TO, "domain")).thenReturn(List.of(
                new ConnectorMessageReportDto(
                    2026, 3, "party_a", "service_a", ConnectorMessageDirection.BACKEND_TO_GATEWAY,
                    7),
                new ConnectorMessageReportDto(
                    2026, 4, "party_b", "service_b", ConnectorMessageDirection.GATEWAY_TO_BACKEND,
                    2)
            ));

            var reports = repository.computeReport(FILTER, "domain");

            assertThat(reports).hasSize(2);
            assertThat(reports.getFirst().year()).isEqualTo(2026);
            assertThat(reports.getFirst().month()).isEqualTo(3);
            assertThat(reports.getFirst().party()).isEqualTo("party_a");
            assertThat(reports.getFirst().service()).isEqualTo("service_a");
            assertThat(reports.getFirst().direction())
                .isEqualTo(ConnectorMessageDirection.BACKEND_TO_GATEWAY);
            assertThat(reports.getFirst().total()).isEqualTo(7);
            assertThat(reports.get(1).party()).isEqualTo("party_b");
        }

        @Test
        void should_return_an_empty_list_when_there_is_no_report() {
            when(jpaRepository.computeReports(FROM, TO, null)).thenReturn(List.of());

            assertThat(repository.computeReport(FILTER, null)).isEmpty();
        }

        @Test
        void should_throw_when_the_date_filter_is_null() {
            assertThrows(
                NullPointerException.class,
                () -> repository.computeReport(null, "domain")
            );
        }
    }
}
