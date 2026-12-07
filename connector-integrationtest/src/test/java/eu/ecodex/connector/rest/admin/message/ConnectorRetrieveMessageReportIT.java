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

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.WithMessageData;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.application.port.query.stats.report.summary.ConnectorMessageReportSummary;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.ParameterizedTypeReference;

@DisplayName("ConnectorRetrieveMessageReportIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorRetrieveMessageReportIT extends AbstractIntegrationTest {

    @Test
    @WithMessageData
    @WithUsers
    void should_retrieve_report_of_connector_messages() {
        apiClient.get()
            .uri("/api/v1/admin/messages/reports")
            .headers(asAdmin())
            .exchange()
            .expectStatus().isOk()
            .expectBody(new ParameterizedTypeReference<ConnectorMessageReportSummary>() {
            })
            .value(reports -> {
                assertThat(reports).isNotNull();
                assert reports != null;
                assertThat(reports.parties()).hasSize(2);
                assertThat(reports.parties().containsAll(List.of("RE", "BL")));
                assertThat(reports.services()).hasSize(1);
                assertThat(reports.months()).hasSize(1);
                assertThat(reports.years()).hasSize(1);

                var year1 = reports.years().getFirst();
                assertThat(year1).isNotNull();
                assertThat(year1.year()).isPositive();
                assertThat(year1.months()).hasSize(1);

                var month1 = year1.months().getFirst();
                assertThat(month1).isNotNull();
                assertThat(month1.month()).isPositive();
                assertThat(month1.totalInbound()).isEqualTo(3);
                assertThat(month1.totalOutbound()).isEqualTo(1);
                assertThat(month1.total())
                    .isEqualTo(month1.totalOutbound() + month1.totalInbound());

                assertThat(month1.reports()).hasSize(2);
                var monthReport1 = month1.reports().getFirst();
                assertThat(monthReport1).isNotNull();
                assertThat(monthReport1.party()).isEqualTo("BL");
                assertThat(monthReport1.service()).isEqualTo("Connector-TEST");
                assertThat(monthReport1.inbound()).isEqualTo(3);
                assertThat(monthReport1.outbound()).isZero();
                assertThat(monthReport1.total())
                    .isEqualTo(monthReport1.inbound() + monthReport1.outbound());

                var monthReport2 = month1.reports().get(1);
                assertThat(monthReport2).isNotNull();
                assertThat(monthReport2.party()).isEqualTo("RE");
                assertThat(monthReport2.service()).isEqualTo("Connector-TEST");
                assertThat(monthReport2.inbound()).isZero();
                assertThat(monthReport2.outbound()).isEqualTo(1);
                assertThat(monthReport2.total())
                    .isEqualTo(monthReport2.inbound() + monthReport2.outbound());
            });
    }
}
