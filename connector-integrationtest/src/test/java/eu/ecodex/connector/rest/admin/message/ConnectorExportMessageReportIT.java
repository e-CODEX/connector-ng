/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.admin.message;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.WithMessageData;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.application.port.query.stats.report.ConnectorMessageReportExportFormat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@DisplayName("ConnectorExportMessageReportIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorExportMessageReportIT extends AbstractIntegrationTest {

    @WithMessageData
    @WithUsers
    @ParameterizedTest
    @EnumSource(ConnectorMessageReportExportFormat.class)
    void should_export_report_of_connector_messages(ConnectorMessageReportExportFormat format) {
        byte[] body = apiClient.get()
            .uri(uriBuilder -> uriBuilder
                .path("/api/v1/admin/messages/reports/export")
                .queryParam("format", format)
                .build())
            .headers(asAdmin())
            .exchange()
            .expectStatus().isOk()
            .expectHeader().contentType(format.getContentType())
            .expectBody(byte[].class)
            .returnResult()
            .getResponseBody();

        assertThat(body).isNotNull().isNotEmpty();
    }
}
