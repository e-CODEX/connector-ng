/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.admin.attachment;

import static java.util.Map.entry;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.WithMessageAttachments;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.application.port.query.paging.ConnectorPageResult;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.ConnectorAttachmentDto;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.util.UriComponentsBuilder;

@DisplayName("ConnectorListAttachmentsIT REST")
@WithoutDefaultBusinessDomain
class ConnectorListAttachmentsIT extends AbstractIntegrationTest {
    private static final String URL = "/api/v1/admin/attachments";
    private static final String MESSAGE_ID = "fd2f35e0-1981-4d21-b718-10a802e884b0@connector.ecodex.eu";
    private static final Instant NOW = Instant.now();

    static Stream<Arguments> attachmentFilters() {
        return Stream.of(
            arguments(new AttachmentFilter(null, null, null, null, null, null), 15),
            arguments(new AttachmentFilter(MESSAGE_ID, null, null, null, null, null), 4),
            arguments(new AttachmentFilter(MESSAGE_ID, "fake_file.pdf", null, null, null, null), 2),
            arguments(
                new AttachmentFilter(
                    MESSAGE_ID,
                    "fake_file.pdf",
                    "ATTACHMENT",
                    null,
                    NOW.minus(1, ChronoUnit.HOURS).toString(),
                    NOW.plus(1, ChronoUnit.HOURS).toString()
                ), 2
            ),
            arguments(
                new AttachmentFilter(
                    MESSAGE_ID,
                    "fake_file.pdf",
                    "ATTACHMENT",
                    "S3_BUCKET",
                    null,
                    null
                ),
                2
            ),
            arguments(
                new AttachmentFilter(
                    null,
                    "fake_file",
                    "ATTACHMENT",
                    "S3_BUCKET",
                    null,
                    null
                ), 4
            ),
            arguments(new AttachmentFilter(null, "fake_file", "ATTACHMENT", null, null, null), 4),
            arguments(new AttachmentFilter(null, "fake_file", null, null, null, null), 4),
            arguments(new AttachmentFilter(null, null, "ATTACHMENT", null, null, null), 4),
            arguments(new AttachmentFilter(null, null, null, "S3_BUCKET", null, null), 15)
        );
    }

    @ParameterizedTest(name = "[{index}] {0}")
    @MethodSource("attachmentFilters")
    @WithMessageAttachments
    @WithUsers
    void should_list_attachments(AttachmentFilter filter, int expectedSize) {
        var uri = UriComponentsBuilder
            .fromUriString(URL)
            .queryParamIfPresent(
                "messageIdentifier",
                Optional.ofNullable(filter.messageIdentifier())
            )
            .queryParamIfPresent("name", Optional.ofNullable(filter.filename()))
            .queryParamIfPresent("types", Optional.ofNullable(filter.type()))
            .queryParamIfPresent("storage", Optional.ofNullable(filter.storage()))
            .queryParamIfPresent("from", Optional.ofNullable(filter.from()))
            .queryParamIfPresent("to", Optional.ofNullable(filter.to()))
            .build()
            .toUri();

        apiClient.get()
                 .uri(uri)
                 .accept(MediaType.APPLICATION_JSON)
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().isOk()
                 .expectBody(new ParameterizedTypeReference<ConnectorPageResult<ConnectorAttachmentDto>>() {
                 })
                 .value(result -> assertThat(result)
                     .isNotNull()
                     .satisfies(r -> {
                         assertThat(r.content()).hasSize(expectedSize);
                         assertThat(r.size()).isEqualTo(expectedSize);
                         assertThat(r.totalElements()).isEqualTo(expectedSize);
                         assertThat(r.totalPages()).isEqualTo(1);
                     }));
    }

    record AttachmentFilter(
        String messageIdentifier,
        String filename,
        String type,
        String storage,
        String from,
        String to
    ) {
        @Override
        public @NonNull String toString() {
            return Stream.of(
                             entry("messageIdentifier", messageIdentifier),
                             entry("name", filename),
                             entry("type", type),
                             entry("storage", storage),
                             entry("from", from),
                             entry("to", to)
                         )
                         .filter(e -> e.getValue() != null)
                         .map(e -> e.getKey() + "=" + e.getValue())
                         .collect(Collectors.joining(", ", "{", "}"));
        }
    }
}
