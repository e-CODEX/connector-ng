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
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import eu.ecodex.connector.application.port.spi.ConnectorMessageStatsRepository;
import eu.ecodex.connector.domain.model.filter.ConnectorDateRangeFilter;
import eu.ecodex.connector.domain.model.message.ConnectorMessageDirection;
import eu.ecodex.connector.domain.model.message.stats.report.ConnectorMessageReport;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.AbstractRepositoryTest;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithMessageAs4Properties;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@SuppressWarnings("ALL")
@DisplayName("ConnectorDBMessageStatsRepository")
class ConnectorDBMessageStatsRepositoryTest extends AbstractRepositoryTest {
    private static final Instant OLD = Instant.parse("2020-05-10T10:00:00Z");
    private static final ConnectorDateRangeFilter EVERYTHING =
        ConnectorDateRangeFilter.of(null, null);
    private static final ConnectorDateRangeFilter AROUND_OLD = ConnectorDateRangeFilter.of(
        Instant.parse("2020-01-01T00:00:00Z"), Instant.parse("2020-12-31T23:59:59Z"));

    @Autowired
    private ConnectorMessageStatsRepository repository;

    private long count(String where) {
        return jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM connector_messages WHERE " + where, Long.class);
    }

    private void age(String direction, String state) {
        jdbcTemplate.update(
            "UPDATE connector_messages SET created_at = ?, " + state
                + " WHERE id = (SELECT MIN(id) FROM connector_messages WHERE direction = ?)",
            java.sql.Timestamp.from(OLD), direction);
        flushAndClear();
    }

    @Nested
    @DisplayName("find all")
    class FindAll {
        @Test
        @WithMessageAs4Properties
        void should_count_the_messages_of_each_direction() {
            var stats = repository.findAll(EVERYTHING, null);

            assertThat(stats.all().total()).isEqualTo(count("1 = 1"));
            assertThat(stats.outbound().total()).isEqualTo(count("direction = 'BACKEND_TO_GATEWAY'"));
            assertThat(stats.inbound().total()).isEqualTo(count("direction = 'GATEWAY_TO_BACKEND'"));
            assertThat(stats.all().total())
                .isEqualTo(stats.outbound().total() + stats.inbound().total());
        }

        @Test
        @WithMessageAs4Properties
        void should_compute_the_delivered_rejected_and_pending_messages() {
            jdbcTemplate.update("UPDATE connector_messages SET confirmed_at = now() WHERE id = "
                + "(SELECT MIN(id) FROM connector_messages WHERE direction = 'BACKEND_TO_GATEWAY')");
            jdbcTemplate.update("UPDATE connector_messages SET rejected_at = now() WHERE id = "
                + "(SELECT MIN(id) FROM connector_messages WHERE direction = 'GATEWAY_TO_BACKEND')");
            flushAndClear();

            var stats = repository.findAll(EVERYTHING, null);

            assertThat(stats.all().delivered()).isEqualTo(1);
            assertThat(stats.all().rejected()).isEqualTo(1);
            assertThat(stats.all().pending()).isEqualTo(stats.all().total() - 2);
            assertThat(stats.outbound().delivered()).isEqualTo(1);
            assertThat(stats.outbound().rejected()).isZero();
            assertThat(stats.outbound().pending()).isEqualTo(stats.outbound().total() - 1);
            assertThat(stats.inbound().delivered()).isZero();
            assertThat(stats.inbound().rejected()).isEqualTo(1);
            assertThat(stats.inbound().pending()).isEqualTo(stats.inbound().total() - 1);
        }

        @Test
        @WithMessageAs4Properties
        void should_only_count_the_messages_created_in_the_date_range() {
            age("BACKEND_TO_GATEWAY", "confirmed_at = now()");

            var stats = repository.findAll(AROUND_OLD, null);

            assertThat(stats.all().total()).isEqualTo(1);
            assertThat(stats.outbound().total()).isEqualTo(1);
            assertThat(stats.outbound().delivered()).isEqualTo(1);
            assertThat(stats.inbound().total()).isZero();
        }

        @Test
        @WithMessageAs4Properties
        void should_only_count_the_messages_of_the_business_domain() {
            var identifier = jdbcTemplate.queryForObject(
                "SELECT identifier FROM connector_business_domains WHERE id = 1", String.class);

            assertThat(repository.findAll(EVERYTHING, identifier).all().total())
                .isEqualTo(count("business_domain_id = 1"));
            assertThat(repository.findAll(EVERYTHING, "unknown").all().total()).isZero();
        }

        @Test
        void should_return_zero_stats_when_there_is_no_message() {
            var stats = repository.findAll(EVERYTHING, null);

            assertThat(stats.all().total()).isZero();
            assertThat(stats.all().pending()).isZero();
            assertThat(stats.outbound().total()).isZero();
            assertThat(stats.inbound().total()).isZero();
        }

        @Test
        void should_throw_when_the_date_filter_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.findAll(null, "domain"));
        }
    }

    @Nested
    @DisplayName("compute report")
    class ComputeReport {
        @Test
        @WithMessageAs4Properties
        void should_count_the_messages_with_as4_properties_by_direction() {
            var reports = repository.computeReport(EVERYTHING, null);

            var withProperties = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM connector_message_as4_properties p"
                    + " JOIN connector_messages m ON m.id = p.message_id"
                    + " WHERE m.direction IN ('BACKEND_TO_GATEWAY', 'GATEWAY_TO_BACKEND')",
                Long.class);
            assertThat(reports).isNotEmpty();
            assertThat(reports).extracting(ConnectorMessageReport::total)
                .allSatisfy(total -> assertThat(total).isPositive());
            assertThat(reports.stream().mapToLong(ConnectorMessageReport::total).sum())
                .isEqualTo(withProperties);
            assertThat(reports).extracting(ConnectorMessageReport::direction)
                .containsOnly(
                    ConnectorMessageDirection.BACKEND_TO_GATEWAY,
                    ConnectorMessageDirection.GATEWAY_TO_BACKEND);
            assertThat(reports).extracting(ConnectorMessageReport::service)
                .doesNotContainNull();
        }

        @Test
        @WithMessageAs4Properties
        void should_group_by_year_and_month_and_list_the_most_recent_first() {
            age("BACKEND_TO_GATEWAY", "confirmed_at = now()");

            var reports = repository.computeReport(EVERYTHING, null);

            assertThat(reports).extracting(ConnectorMessageReport::year)
                .contains(2020, Instant.now().atZone(java.time.ZoneOffset.UTC).getYear());
            assertThat(reports.getFirst().year()).isGreaterThan(reports.getLast().year());
            assertThat(reports.getLast().year()).isEqualTo(2020);
            assertThat(reports.getLast().month()).isEqualTo(5);
        }

        @Test
        @WithMessageAs4Properties
        void should_only_report_the_messages_created_in_the_date_range() {
            age("GATEWAY_TO_BACKEND", "confirmed_at = now()");

            var reports = repository.computeReport(AROUND_OLD, null);

            assertThat(reports).isNotEmpty();
            assertThat(reports).extracting(ConnectorMessageReport::year).containsOnly(2020);
            assertThat(reports).extracting(ConnectorMessageReport::direction)
                .containsOnly(ConnectorMessageDirection.GATEWAY_TO_BACKEND);
        }

        @Test
        @WithMessageAs4Properties
        void should_return_an_empty_list_for_an_unknown_business_domain() {
            assertThat(repository.computeReport(EVERYTHING, "unknown")).isEmpty();
        }

        @Test
        void should_return_an_empty_list_when_there_is_no_message() {
            assertThat(repository.computeReport(EVERYTHING, null)).isEmpty();
        }

        @Test
        void should_throw_when_the_date_filter_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.computeReport(null, "domain"));
        }
    }
}
