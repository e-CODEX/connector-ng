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
import eu.ecodex.connector.application.port.query.stats.report.summary.MonthReportSummary;
import eu.ecodex.connector.application.port.query.stats.report.summary.YearReportSummary;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@SuppressWarnings("ALL")
@DisplayName("ConnectorMessageReportXlsxExporter")
class ConnectorMessageReportXlsxExporterTest {
    private static final String SHEET_NAME = "Connector Message Report";

    private final ConnectorMessageReportXlsxExporter exporter =
        new ConnectorMessageReportXlsxExporter();

    private static ConnectorMessageReportSummaryItem item(
        String party, String service, long inbound, long outbound) {
        return new ConnectorMessageReportSummaryItem(
            party, service, inbound, outbound, inbound + outbound
        );
    }

    private static MonthReportSummary month(
        int month, String label, ConnectorMessageReportSummaryItem... items) {
        var inbound = 0L;
        var outbound = 0L;
        for (var item : items) {
            inbound += item.inbound();
            outbound += item.outbound();
        }
        return new MonthReportSummary(
            month, label, inbound, outbound, inbound + outbound, List.of(items)
        );
    }

    private static ConnectorMessageReportSummary summary(YearReportSummary... years) {
        return new ConnectorMessageReportSummary(
            List.of("service"), List.of("party"), List.of(), List.of(years)
        );
    }

    private static XSSFWorkbook read(byte[] content) {
        try (var in = new ByteArrayInputStream(content)) {
            return new XSSFWorkbook(in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Cell cell(Sheet sheet, int row, int column) {
        return sheet.getRow(row).getCell(column);
    }

    private static String text(Sheet sheet, int row, int column) {
        return cell(sheet, row, column).getStringCellValue();
    }

    private static long number(Sheet sheet, int row, int column) {
        return (long) cell(sheet, row, column).getNumericCellValue();
    }

    private Sheet export(ConnectorMessageReportSummary summary) {
        return read(exporter.export(summary)).getSheet(SHEET_NAME);
    }

    @Test
    void should_export_in_the_xlsx_format() {
        assertThat(exporter.getFormat()).isEqualTo(ConnectorMessageReportExportFormat.XLSX);
    }

    @Test
    void should_fail_when_the_summary_is_null() {
        assertThatNullPointerException().isThrownBy(() -> exporter.export(null));
    }

    @Test
    void should_produce_a_workbook_with_a_single_named_sheet() {
        var workbook = read(exporter.export(summary()));

        assertThat(workbook.getNumberOfSheets()).isEqualTo(1);
        assertThat(workbook.getSheetName(0)).isEqualTo(SHEET_NAME);
    }

    @Test
    void should_write_the_header_on_the_first_row() {
        var sheet = export(summary());

        assertThat(sheet.getRow(0).getPhysicalNumberOfCells()).isEqualTo(5);
        assertThat(text(sheet, 0, 0)).isEqualTo("Party");
        assertThat(text(sheet, 0, 1)).isEqualTo("Service");
        assertThat(text(sheet, 0, 2)).isEqualTo("Inbound");
        assertThat(text(sheet, 0, 3)).isEqualTo("Outbound");
        assertThat(text(sheet, 0, 4)).isEqualTo("Total");
    }

    @Test
    void should_write_the_header_in_bold() {
        var workbook = read(exporter.export(summary()));
        var style = workbook.getSheet(SHEET_NAME).getRow(0).getCell(0).getCellStyle();

        assertThat(workbook.getFontAt(style.getFontIndex()).getBold()).isTrue();
    }

    @Test
    void should_produce_the_same_workbook_content_each_time() {
        var report = summary(new YearReportSummary(
            2026, List.of(
            month(1, "January", item("p", "s", 1, 2))
        )
        ));

        var first = export(report);
        var second = export(report);

        assertThat(second.getLastRowNum()).isEqualTo(first.getLastRowNum());
        assertThat(text(second, 5, 0)).isEqualTo(text(first, 5, 0));
        assertThat(number(second, 5, 4)).isEqualTo(number(first, 5, 4));
    }

    @Nested
    @DisplayName("when there is no data")
    class WhenThereIsNoData {
        @Test
        void should_say_so_under_the_header() {
            var sheet = export(summary());

            assertThat(text(sheet, 2, 0)).isEqualTo("No data for the selected period");
        }

        @Test
        void should_not_write_anything_else() {
            var sheet = export(summary());

            assertThat(sheet.getLastRowNum()).isEqualTo(2);
            assertThat(sheet.getMergedRegions()).isEmpty();
        }
    }

    @Nested
    @DisplayName("when a year has one month")
    class WhenAYearHasOneMonth {
        private final Sheet sheet = export(summary(new YearReportSummary(
            2026, List.of(
            month(
                1, "January",
                item("party-1", "service-1", 3, 4),
                item("party-2", "service-2", 10, 0)
            )
        )
        )));

        @Test
        void should_write_the_year_with_its_number_of_months() {
            assertThat(number(sheet, 2, 0)).isEqualTo(2026);
            assertThat(text(sheet, 2, 4)).isEqualTo("1 month");
        }

        @Test
        void should_write_the_title_of_the_month_over_the_five_columns() {
            assertThat(text(sheet, 4, 0)).isEqualTo("January");
            assertThat(sheet.getMergedRegions())
                .containsExactly(new CellRangeAddress(4, 4, 0, 4));
        }

        @Test
        void should_write_a_line_for_each_party_and_service() {
            assertThat(text(sheet, 5, 0)).isEqualTo("party-1");
            assertThat(text(sheet, 5, 1)).isEqualTo("service-1");
            assertThat(number(sheet, 5, 2)).isEqualTo(3);
            assertThat(number(sheet, 5, 3)).isEqualTo(4);
            assertThat(number(sheet, 5, 4)).isEqualTo(7);

            assertThat(text(sheet, 6, 0)).isEqualTo("party-2");
            assertThat(text(sheet, 6, 1)).isEqualTo("service-2");
            assertThat(number(sheet, 6, 2)).isEqualTo(10);
            assertThat(number(sheet, 6, 3)).isZero();
            assertThat(number(sheet, 6, 4)).isEqualTo(10);
        }

        @Test
        void should_write_the_totals_of_the_month_after_the_lines() {
            assertThat(text(sheet, 7, 0)).isEqualTo("Total");
            assertThat(cell(sheet, 7, 1).getCellType()).isEqualTo(CellType.BLANK);
            assertThat(number(sheet, 7, 2)).isEqualTo(13);
            assertThat(number(sheet, 7, 3)).isEqualTo(4);
            assertThat(number(sheet, 7, 4)).isEqualTo(17);
        }

        @Test
        void should_not_create_any_row_after_the_totals() {
            assertThat(sheet.getLastRowNum()).isEqualTo(7);
        }

        @Test
        void should_write_the_counts_as_numbers_with_a_thousands_separator() {
            assertThat(cell(sheet, 5, 2).getCellType()).isEqualTo(CellType.NUMERIC);
            assertThat(cell(sheet, 5, 2).getCellStyle().getDataFormatString())
                .isEqualTo("#,##0");
            assertThat(cell(sheet, 7, 4).getCellStyle().getDataFormatString())
                .isEqualTo("#,##0");
        }
    }

    @Nested
    @DisplayName("when the report spans several months and years")
    class WhenTheReportSpansSeveralMonthsAndYears {
        private final Sheet sheet = export(summary(
            new YearReportSummary(
                2025, List.of(
                month(11, "November", item("p", "s", 1, 1)),
                month(12, "December", item("p", "s", 2, 2))
            )
            ),
            new YearReportSummary(
                2026, List.of(
                month(1, "January", item("p", "s", 3, 3))
            )
            )
        ));

        @Test
        void should_write_the_number_of_months_in_the_plural() {
            assertThat(text(sheet, 2, 4)).isEqualTo("2 months");
        }

        @Test
        void should_write_the_months_of_a_year_one_after_the_other() {
            assertThat(text(sheet, 4, 0)).isEqualTo("November");
            assertThat(text(sheet, 5, 0)).isEqualTo("p");
            assertThat(text(sheet, 6, 0)).isEqualTo("Total");
            assertThat(text(sheet, 8, 0)).isEqualTo("December");
            assertThat(number(sheet, 10, 4)).isEqualTo(4);
        }

        @Test
        void should_write_the_years_in_the_order_of_the_summary() {
            assertThat(number(sheet, 2, 0)).isEqualTo(2025);
            assertThat(number(sheet, 13, 0)).isEqualTo(2026);
            assertThat(text(sheet, 13, 4)).isEqualTo("1 month");
            assertThat(text(sheet, 15, 0)).isEqualTo("January");
        }

        @Test
        void should_merge_the_title_of_each_month() {
            assertThat(sheet.getMergedRegions()).containsExactly(
                new CellRangeAddress(4, 4, 0, 4),
                new CellRangeAddress(8, 8, 0, 4),
                new CellRangeAddress(15, 15, 0, 4)
            );
        }
    }

    @Nested
    @DisplayName("when a value is not a plain name")
    class WhenAValueIsNotAPlainName {
        @ParameterizedTest
        @ValueSource(strings = {
            "=HYPERLINK(\"http://evil.example\",\"x\")", "+1+1", "-2+3", "@SUM(A1)", "\tcmd"
        })
        void should_write_a_value_which_looks_like_a_formula_as_text(String value) {
            var sheet = export(summary(new YearReportSummary(
                2026, List.of(
                month(1, "January", item(value, value, 1, 1))
            )
            )));

            assertThat(cell(sheet, 5, 0).getCellType()).isEqualTo(CellType.STRING);
            assertThat(text(sheet, 5, 0)).isEqualTo(value);
            assertThat(cell(sheet, 5, 1).getCellType()).isEqualTo(CellType.STRING);
            assertThat(text(sheet, 5, 1)).isEqualTo(value);
        }

        @Test
        void should_write_a_missing_party_and_service_as_an_empty_cell() {
            var sheet = export(summary(new YearReportSummary(
                2026, List.of(
                month(1, "January", item(null, null, 1, 1))
            )
            )));

            assertThat(text(sheet, 5, 0)).isEmpty();
            assertThat(text(sheet, 5, 1)).isEmpty();
            assertThat(number(sheet, 5, 4)).isEqualTo(2);
        }

        @Test
        void should_keep_large_counts_exact() {
            var sheet = export(summary(new YearReportSummary(
                2026, List.of(
                month(1, "January", item("p", "s", 1_234_567_890L, 1))
            )
            )));

            assertThat(number(sheet, 5, 2)).isEqualTo(1_234_567_890L);
            assertThat(number(sheet, 5, 4)).isEqualTo(1_234_567_891L);
        }
    }
}
