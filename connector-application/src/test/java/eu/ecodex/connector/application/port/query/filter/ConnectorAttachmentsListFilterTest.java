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
import eu.ecodex.connector.domain.model.message.attachment.ConnectorAttachmentStorage;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorAttachmentType;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@SuppressWarnings("DataFlowIssue")
@DisplayName("ConnectorAttachmentsListFilter")
class ConnectorAttachmentsListFilterTest {
    private final ConnectorPageRequest pageRequest = ConnectorPageRequest.of(0, 10);

    @Test
    void should_have_no_criteria_when_built_from_a_page_request_only() {
        var filter = ConnectorAttachmentsListFilter.of(pageRequest);

        assertThat(filter.pageRequest()).isEqualTo(pageRequest);
        assertThat(filter.messageIdentifier()).isNull();
        assertThat(filter.name()).isNull();
        assertThat(filter.types()).isEmpty();
        assertThat(filter.storages()).isEmpty();
        assertThat(filter.dateFilter()).isNull();
    }

    @Test
    void should_keep_the_criteria() {
        var dateFilter = ConnectorDateRangeFilter.of(Instant.EPOCH, Instant.now());

        var filter = ConnectorAttachmentsListFilter.of(
            pageRequest, "message-1", "file.pdf",
            List.of(ConnectorAttachmentType.ATTACHMENT),
            List.of(ConnectorAttachmentStorage.S3_BUCKET),
            dateFilter
        );

        assertThat(filter.messageIdentifier()).isEqualTo("message-1");
        assertThat(filter.name()).isEqualTo("file.pdf");
        assertThat(filter.types()).containsExactly(ConnectorAttachmentType.ATTACHMENT);
        assertThat(filter.storages()).containsExactly(ConnectorAttachmentStorage.S3_BUCKET);
        assertThat(filter.dateFilter()).isEqualTo(dateFilter);
    }

    @Test
    void should_treat_missing_types_and_storages_as_empty_lists() {
        var filter = ConnectorAttachmentsListFilter.builder()
                                                   .pageRequest(pageRequest)
                                                   .types(null)
                                                   .storages(null)
                                                   .build();

        assertThat(filter.types()).isEmpty();
        assertThat(filter.storages()).isEmpty();
    }

    @Test
    void should_not_change_when_the_given_lists_change() {
        var types = new ArrayList<>(List.of(ConnectorAttachmentType.ATTACHMENT));

        var filter = ConnectorAttachmentsListFilter.builder()
                                                   .pageRequest(pageRequest)
                                                   .types(types)
                                                   .build();
        types.add(ConnectorAttachmentType.ASICS);

        assertThat(filter.types()).containsExactly(ConnectorAttachmentType.ATTACHMENT);
        assertThatThrownBy(() -> filter.types().add(ConnectorAttachmentType.ASICS))
            .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void should_require_a_page_request() {
        assertThatThrownBy(() -> ConnectorAttachmentsListFilter.of(null))
            .isInstanceOf(NullPointerException.class);
    }
}
