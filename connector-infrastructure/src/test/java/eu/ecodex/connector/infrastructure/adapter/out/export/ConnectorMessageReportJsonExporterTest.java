/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.export;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import eu.ecodex.connector.application.port.query.stats.report.ConnectorMessageReportExportFormat;
import eu.ecodex.connector.application.port.query.stats.report.summary.ConnectorMessageReportSummary;
import eu.ecodex.connector.application.port.query.stats.report.summary.ConnectorMessageReportSummaryItem;
import eu.ecodex.connector.application.port.query.stats.report.summary.MonthKey;
import eu.ecodex.connector.application.port.query.stats.report.summary.MonthReportSummary;
import eu.ecodex.connector.application.port.query.stats.report.summary.YearReportSummary;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@DisplayName("ConnectorMessageReportJsonExporter")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod", "DataFlowIssue"})
class ConnectorMessageReportJsonExporterTest {
    private final ConnectorMessageReportJsonExporter exporter =
        new ConnectorMessageReportJsonExporter();

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static ConnectorMessageReportSummary summary() {
        var january = new MonthReportSummary(
            1, "January", 3, 4, 7, List.of(
            new ConnectorMessageReportSummaryItem("party-1", "service-1", 3, 4, 7)
        )
        );
        var february = new MonthReportSummary(
            2, "February", 10, 0, 10, List.of(
            new ConnectorMessageReportSummaryItem("party-2", "service-2", 10, 0, 10)
        )
        );

        return new ConnectorMessageReportSummary(
            List.of("service-1", "service-2"),
            List.of("party-1", "party-2"),
            List.of(new MonthKey(2026, 1), new MonthKey(2026, 2)),
            List.of(new YearReportSummary(2026, List.of(january, february)))
        );
    }

    private JsonNode exportAsJson(ConnectorMessageReportSummary summary) {
        return objectMapper.readTree(exporter.export(summary));
    }

    @Test
    void should_export_in_the_json_format() {
        assertThat(exporter.getFormat()).isEqualTo(ConnectorMessageReportExportFormat.JSON);
    }

    @Test
    void should_fail_when_the_summary_is_null() {
        assertThatNullPointerException().isThrownBy(() -> exporter.export(null));
    }

    @Test
    void should_produce_valid_utf8_json() {
        var content = exporter.export(summary());

        var json = new String(content, StandardCharsets.UTF_8);

        assertThat(json).startsWith("{").endsWith("}");
        assertThat(objectMapper.readTree(json).isObject()).isTrue();
    }

    @Test
    void should_export_the_services_the_parties_and_the_months() {
        var json = exportAsJson(summary());

        assertThat(json.get("services").valueStream().map(JsonNode::asString))
            .containsExactly("service-1", "service-2");
        assertThat(json.get("parties").valueStream().map(JsonNode::asString))
            .containsExactly("party-1", "party-2");
        assertThat(json.get("months")).hasSize(2);
        assertThat(json.get("months").get(0).get("year").asInt()).isEqualTo(2026);
        assertThat(json.get("months").get(1).get("month").asInt()).isEqualTo(2);
    }

    @Test
    void should_export_the_years_with_their_months() {
        var years = exportAsJson(summary()).get("years");

        assertThat(years).hasSize(1);
        assertThat(years.get(0).get("year").asInt()).isEqualTo(2026);
        assertThat(years.get(0).get("months")).hasSize(2);
    }

    @Test
    void should_export_the_totals_of_each_month() {
        var january = exportAsJson(summary()).get("years").get(0).get("months").get(0);

        assertThat(january.get("month").asInt()).isEqualTo(1);
        assertThat(january.get("label").asString()).isEqualTo("January");
        assertThat(january.get("totalInbound").asLong()).isEqualTo(3);
        assertThat(january.get("totalOutbound").asLong()).isEqualTo(4);
        assertThat(january.get("total").asLong()).isEqualTo(7);
    }

    @Test
    void should_export_a_line_for_each_party_and_service() {
        var reports = exportAsJson(summary()).get("years").get(0).get("months").get(1)
                                             .get("reports");

        assertThat(reports).hasSize(1);
        assertThat(reports.get(0).get("party").asString()).isEqualTo("party-2");
        assertThat(reports.get(0).get("service").asString()).isEqualTo("service-2");
        assertThat(reports.get(0).get("inbound").asLong()).isEqualTo(10);
        assertThat(reports.get(0).get("outbound").asLong()).isZero();
        assertThat(reports.get(0).get("total").asLong()).isEqualTo(10);
    }

    @Test
    void should_export_the_counts_as_numbers() {
        var line = exportAsJson(summary()).get("years").get(0).get("months").get(0)
                                          .get("reports").get(0);

        assertThat(line.get("inbound").isNumber()).isTrue();
        assertThat(line.get("outbound").isNumber()).isTrue();
        assertThat(line.get("total").isNumber()).isTrue();
    }

    @Test
    void should_keep_large_counts_exact() {
        var month = new MonthReportSummary(
            1, "January", 1_234_567_890L, 1, 1_234_567_891L, List.of(
            new ConnectorMessageReportSummaryItem("p", "s", 1_234_567_890L, 1, 1_234_567_891L)
        )
        );
        var summary = new ConnectorMessageReportSummary(
            List.of("s"), List.of("p"), List.of(new MonthKey(2026, 1)),
            List.of(new YearReportSummary(2026, List.of(month)))
        );

        var line = exportAsJson(summary).get("years").get(0).get("months").get(0)
                                        .get("reports").get(0);

        assertThat(line.get("inbound").asLong()).isEqualTo(1_234_567_890L);
        assertThat(line.get("total").asLong()).isEqualTo(1_234_567_891L);
    }

    @Test
    void should_export_an_empty_report_with_empty_lists() {
        var json = exportAsJson(new ConnectorMessageReportSummary(
            List.of(), List.of(), List.of(), List.of()
        ));

        assertThat(json.get("services")).isEmpty();
        assertThat(json.get("parties")).isEmpty();
        assertThat(json.get("months")).isEmpty();
        assertThat(json.get("years")).isEmpty();
    }

    @Test
    void should_export_a_missing_name_as_null() {
        var month = new MonthReportSummary(
            1, "January", 1, 1, 2, List.of(
            new ConnectorMessageReportSummaryItem(null, null, 1, 1, 2)
        )
        );
        var summary = new ConnectorMessageReportSummary(
            List.of(), List.of(), List.of(),
            List.of(new YearReportSummary(2026, List.of(month)))
        );

        var line = exportAsJson(summary).get("years").get(0).get("months").get(0)
                                        .get("reports").get(0);

        assertThat(line.get("party").isNull()).isTrue();
        assertThat(line.get("service").isNull()).isTrue();
    }

    @Test
    void should_keep_special_characters_of_a_name() {
        var name = "party \"quoted\" \\ é €";
        var month = new MonthReportSummary(
            1, "January", 1, 1, 2, List.of(
            new ConnectorMessageReportSummaryItem(name, name, 1, 1, 2)
        )
        );
        var summary = new ConnectorMessageReportSummary(
            List.of(), List.of(name), List.of(),
            List.of(new YearReportSummary(2026, List.of(month)))
        );

        var json = exportAsJson(summary);

        assertThat(json.get("parties").get(0).asString()).isEqualTo(name);
        assertThat(json.get("years").get(0).get("months").get(0).get("reports").get(0)
                       .get("party").asString()).isEqualTo(name);
    }

    @Test
    void should_produce_the_same_content_each_time() {
        assertThat(exporter.export(summary())).isEqualTo(exporter.export(summary()));
    }
}
