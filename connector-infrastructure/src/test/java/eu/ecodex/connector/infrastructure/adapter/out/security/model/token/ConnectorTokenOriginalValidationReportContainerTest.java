/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.security.model.token;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import eu.europa.esig.dss.validation.reports.Reports;
import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

class ConnectorTokenOriginalValidationReportContainerTest {
    private static final String NAMESPACE = "http://dss.esig.europa.eu/validation/simple-report";
    private static final String REPORT =
        "<SimpleReport xmlns=\"" + NAMESPACE + "\">"
            + "<ValidationTime>2026-11-30T10:00:00Z</ValidationTime></SimpleReport>";

    private static Reports reportsWith(String simpleReport) {
        var reports = mock(Reports.class);
        when(reports.getXmlSimpleReport()).thenReturn(simpleReport);
        return reports;
    }

    @Test
    void should_add_the_root_element_of_the_simple_report() {
        // Given
        var container = new ConnectorTokenOriginalValidationReportContainer();

        // When
        container.setReports(reportsWith(REPORT));

        // Then
        assertThat(container.getAny()).hasSize(1);
        var element = (Element) container.getAny().getFirst();
        assertThat(element.getLocalName()).isEqualTo("SimpleReport");
        assertThat(element.getNamespaceURI()).isEqualTo(NAMESPACE);
    }

    @Test
    void should_add_nothing_when_the_simple_report_is_blank() {
        // Given
        var container = new ConnectorTokenOriginalValidationReportContainer();

        // When
        container.setReports(reportsWith("  "));

        // Then
        assertThat(container.getAny()).isEmpty();
    }

    @Test
    void should_refuse_a_report_with_a_doctype_declaration() {
        // Given
        var container = new ConnectorTokenOriginalValidationReportContainer();
        var xxe = "<?xml version=\"1.0\"?>"
            + "<!DOCTYPE r [<!ENTITY x SYSTEM \"file:///etc/passwd\">]><r>&x;</r>";

        // When / Then
        assertThatThrownBy(() -> container.setReports(reportsWith(xxe)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Failed to parse XML report into DOM element");
        assertThat(container.getAny()).isEmpty();
    }

    @Test
    void should_refuse_a_malformed_report() {
        // Given
        var container = new ConnectorTokenOriginalValidationReportContainer();

        // When / Then
        assertThatThrownBy(() -> container.setReports(reportsWith("<a><b></a>")))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void should_parse_reports_concurrently() throws Exception {
        // Given
        var executor = Executors.newFixedThreadPool(8);
        var tasks = new ArrayList<Callable<Integer>>();
        for (var i = 0; i < 64; i++) {
            tasks.add(() -> {
                var container = new ConnectorTokenOriginalValidationReportContainer();
                container.setReports(reportsWith(REPORT));
                return container.getAny().size();
            });
        }

        // When
        try {
            var results = executor.invokeAll(tasks);

            // Then
            for (var result : results) {
                assertThat(result.get()).isEqualTo(1);
            }
        } finally {
            executor.shutdownNow();
        }
    }
}
