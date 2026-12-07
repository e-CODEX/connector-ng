/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.query.stats.report;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("ConnectorMessageReportExportFormat")
class ConnectorMessageReportExportFormatTest {
    @ParameterizedTest
    @CsvSource({
        "CSV, text/csv, csv",
        "JSON, application/json, json",
        "XLSX, application/vnd.openxmlformats-officedocument.spreadsheetml.sheet, xlsx"
    })
    void should_expose_the_content_type_and_the_extension_of_the_download(
        ConnectorMessageReportExportFormat format, String contentType, String extension) {
        assertThat(format.getContentType()).isEqualTo(contentType);
        assertThat(format.getExtension()).isEqualTo(extension);
    }
}
