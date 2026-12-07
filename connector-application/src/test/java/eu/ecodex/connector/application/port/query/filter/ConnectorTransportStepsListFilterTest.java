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
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@SuppressWarnings("DataFlowIssue")
@DisplayName("ConnectorTransportStepsListFilter")
class ConnectorTransportStepsListFilterTest {
    private final ConnectorPageRequest pageRequest = ConnectorPageRequest.of(0, 10);

    @Test
    void should_have_no_criteria_when_built_from_a_page_request_only() {
        var filter = ConnectorTransportStepsListFilter.of(pageRequest);

        assertThat(filter.pageRequest()).isEqualTo(pageRequest);
        assertThat(filter.stepOrMessageOrRemoteSystemIdentifier()).isNull();
        assertThat(filter.linkPartnerName()).isNull();
        assertThat(filter.statuses()).isEmpty();
        assertThat(filter.dateFilter()).isNull();
    }

    @Test
    void should_keep_the_criteria() {
        var dateFilter = ConnectorDateRangeFilter.of(Instant.EPOCH, null);

        var filter = ConnectorTransportStepsListFilter.of(
            pageRequest, "step-1", "backend_alice",
            List.of(ConnectorMessageTransportStatus.FAILED), dateFilter
        );

        assertThat(filter.stepOrMessageOrRemoteSystemIdentifier()).isEqualTo("step-1");
        assertThat(filter.linkPartnerName()).isEqualTo("backend_alice");
        assertThat(filter.statuses()).containsExactly(ConnectorMessageTransportStatus.FAILED);
        assertThat(filter.dateFilter()).isEqualTo(dateFilter);
    }

    @Test
    void should_treat_missing_statuses_as_an_empty_list() {
        var filter = ConnectorTransportStepsListFilter.builder()
                                                      .pageRequest(pageRequest)
                                                      .statuses(null)
                                                      .build();

        assertThat(filter.statuses()).isEmpty();
    }

    @Test
    void should_not_change_when_the_given_list_changes() {
        var statuses = new ArrayList<>(List.of(ConnectorMessageTransportStatus.FAILED));

        var filter = ConnectorTransportStepsListFilter.builder()
                                                      .pageRequest(pageRequest)
                                                      .statuses(statuses)
                                                      .build();
        statuses.clear();

        assertThat(filter.statuses()).containsExactly(ConnectorMessageTransportStatus.FAILED);
    }

    @Test
    void should_require_a_page_request() {
        assertThatThrownBy(() -> ConnectorTransportStepsListFilter.of(null))
            .isInstanceOf(NullPointerException.class);
    }
}
