/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.query.stats.report.summary;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import eu.ecodex.connector.application.port.query.stats.report.ConnectorMessageReport;
import eu.ecodex.connector.domain.model.message.ConnectorMessageDirection;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("ConnectorMessageReportSummary")
class ConnectorMessageReportSummaryTest {
    private static final ConnectorMessageDirection INBOUND =
        ConnectorMessageDirection.GATEWAY_TO_BACKEND;
    private static final ConnectorMessageDirection OUTBOUND =
        ConnectorMessageDirection.BACKEND_TO_GATEWAY;

    private static ConnectorMessageReport report(
        int year, int month, String party, String service,
        ConnectorMessageDirection direction, long total) {
        return ConnectorMessageReport.builder()
                                     .year(year)
                                     .month(month)
                                     .party(party)
                                     .service(service)
                                     .direction(direction)
                                     .total(total)
                                     .build();
    }

    @Test
    void should_summarise_no_report_as_empty_lists() {
        var summary = ConnectorMessageReportSummary.of(List.of());

        assertThat(summary.services()).isEmpty();
        assertThat(summary.parties()).isEmpty();
        assertThat(summary.months()).isEmpty();
        assertThat(summary.years()).isEmpty();
    }

    @Nested
    @DisplayName("services, parties and months")
    class ServicesPartiesAndMonths {
        private final ConnectorMessageReportSummary summary = ConnectorMessageReportSummary.of(
            List.of(
                report(2026, 3, "party-b", "service-2", INBOUND, 1),
                report(2025, 12, "party-a", "service-1", OUTBOUND, 1),
                report(2026, 1, "party-b", "service-1", INBOUND, 1),
                report(2026, 3, "party-a", "service-2", OUTBOUND, 1),
                report(2026, 1, "party-b", "service-1", OUTBOUND, 1)
            )
        );

        @Test
        void should_list_each_service_once_in_alphabetical_order() {
            assertThat(summary.services()).containsExactly("service-1", "service-2");
        }

        @Test
        void should_list_each_party_once_in_alphabetical_order() {
            assertThat(summary.parties()).containsExactly("party-a", "party-b");
        }

        @Test
        void should_list_each_month_once_from_the_oldest_to_the_newest() {
            assertThat(summary.months()).containsExactly(
                new MonthKey(2025, 12), new MonthKey(2026, 1), new MonthKey(2026, 3)
            );
        }
    }

    @Nested
    @DisplayName("years and months")
    class YearsAndMonths {
        private final ConnectorMessageReportSummary summary = ConnectorMessageReportSummary.of(
            List.of(
                report(2026, 2, "party", "service", INBOUND, 1),
                report(2025, 12, "party", "service", INBOUND, 1),
                report(2026, 1, "party", "service", INBOUND, 1)
            )
        );

        @Test
        void should_group_the_reports_by_year_in_ascending_order() {
            assertThat(summary.years())
                .extracting(YearReportSummary::year)
                .containsExactly(2025, 2026);
        }

        @Test
        void should_order_the_months_of_a_year_in_ascending_order() {
            assertThat(summary.years().get(1).months())
                .extracting(MonthReportSummary::month)
                .containsExactly(1, 2);
        }

        @Test
        void should_label_each_month_with_its_english_name() {
            assertThat(summary.years().get(0).months())
                .extracting(MonthReportSummary::label)
                .containsExactly("December");
            assertThat(summary.years().get(1).months())
                .extracting(MonthReportSummary::label)
                .containsExactly("January", "February");
        }
    }

    @Nested
    @DisplayName("counts")
    class Counts {
        private final MonthReportSummary january = ConnectorMessageReportSummary.of(List.of(
            report(2026, 1, "party-b", "service-1", INBOUND, 3),
            report(2026, 1, "party-b", "service-1", OUTBOUND, 4),
            report(2026, 1, "party-a", "service-2", INBOUND, 5),
            report(2026, 1, "party-a", "service-1", OUTBOUND, 2),
            report(2026, 1, "party-b", "service-1", INBOUND, 10)
        )).years().getFirst().months().getFirst();

        @Test
        void should_count_the_messages_to_the_backend_as_inbound() {
            var line = january.reports().stream()
                              .filter(item -> item.party().equals("party-a")
                                  && item.service().equals("service-2"))
                              .findFirst().orElseThrow();

            assertThat(line.inbound()).isEqualTo(5);
            assertThat(line.outbound()).isZero();
        }

        @Test
        void should_count_the_messages_to_the_gateway_as_outbound() {
            var line = january.reports().stream()
                              .filter(item -> item.party().equals("party-a")
                                  && item.service().equals("service-1"))
                              .findFirst().orElseThrow();

            assertThat(line.inbound()).isZero();
            assertThat(line.outbound()).isEqualTo(2);
        }

        @Test
        void should_add_up_the_reports_of_the_same_party_service_and_direction() {
            var line = january.reports().stream()
                              .filter(item -> item.party().equals("party-b"))
                              .findFirst().orElseThrow();

            assertThat(line.inbound()).isEqualTo(13);
            assertThat(line.outbound()).isEqualTo(4);
            assertThat(line.total()).isEqualTo(17);
        }

        @Test
        void should_write_one_line_per_party_and_service_ordered_by_party_then_service() {
            assertThat(january.reports())
                .extracting(ConnectorMessageReportSummaryItem::party, ConnectorMessageReportSummaryItem::service)
                .containsExactly(
                    tuple("party-a", "service-1"),
                    tuple("party-a", "service-2"),
                    tuple("party-b", "service-1")
                );
        }

        @Test
        void should_total_the_month_over_all_its_lines() {
            assertThat(january.totalInbound()).isEqualTo(18);
            assertThat(january.totalOutbound()).isEqualTo(6);
            assertThat(january.total()).isEqualTo(24);
        }

        @Test
        void should_not_mix_the_counts_of_different_months() {
            var summary = ConnectorMessageReportSummary.of(List.of(
                report(2026, 1, "party", "service", INBOUND, 1),
                report(2026, 2, "party", "service", INBOUND, 2),
                report(2027, 1, "party", "service", INBOUND, 4)
            ));

            assertThat(summary.years().get(0).months())
                .extracting(MonthReportSummary::total)
                .containsExactly(1L, 2L);
            assertThat(summary.years().get(1).months().getFirst().total()).isEqualTo(4);
        }
    }
}
