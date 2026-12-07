/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.query.filter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.ecodex.connector.application.port.query.paging.ConnectorPageRequest;
import eu.ecodex.connector.domain.model.message.ConnectorMessageDirection;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@SuppressWarnings("DataFlowIssue")
@DisplayName("ConnectorMessagesListFilter")
class ConnectorMessagesListFilterTest {
    private final ConnectorPageRequest pageRequest = ConnectorPageRequest.of(0, 10);

    @Test
    void should_have_no_criteria_when_built_from_a_page_request_only() {
        var filter = ConnectorMessagesListFilter.of(pageRequest);

        assertThat(filter.pageRequest()).isEqualTo(pageRequest);
        assertThat(filter).extracting(
            ConnectorMessagesListFilter::identifier,
            ConnectorMessagesListFilter::backendName,
            ConnectorMessagesListFilter::direction,
            ConnectorMessagesListFilter::businessDomainIdentifier,
            ConnectorMessagesListFilter::service,
            ConnectorMessagesListFilter::action,
            ConnectorMessagesListFilter::dateFilter
        ).containsOnlyNulls();
    }

    @Test
    void should_keep_the_criteria() {
        var dateFilter = ConnectorDateRangeFilter.of(Instant.EPOCH, Instant.now());

        var filter = ConnectorMessagesListFilter.of(
            pageRequest, "id", "backend_alice", ConnectorMessageDirection.BACKEND_TO_GATEWAY,
            "domain", "service", "action", dateFilter
        );

        assertThat(filter.identifier()).isEqualTo("id");
        assertThat(filter.backendName()).isEqualTo("backend_alice");
        assertThat(filter.direction()).isEqualTo(ConnectorMessageDirection.BACKEND_TO_GATEWAY);
        assertThat(filter.businessDomainIdentifier()).isEqualTo("domain");
        assertThat(filter.service()).isEqualTo("service");
        assertThat(filter.action()).isEqualTo("action");
        assertThat(filter.dateFilter()).isEqualTo(dateFilter);
    }

    @Test
    void should_require_a_page_request() {
        assertThatThrownBy(() -> ConnectorMessagesListFilter.of(null))
            .isInstanceOf(NullPointerException.class);
    }
}
