/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentDeletedException;
import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentException;
import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentNotFoundException;
import eu.ecodex.connector.application.port.api.attachment.ConnectorDownloadAttachment;
import eu.ecodex.connector.application.port.api.attachment.ConnectorListAttachments;
import eu.ecodex.connector.application.port.api.attachment.ConnectorRetrieveAttachment;
import eu.ecodex.connector.application.port.query.paging.ConnectorPageResult;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.AbstractWebMvcTest;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.admin.attachment.ConnectorAttachmentAdminController;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.ConnectorAttachmentDto;
import eu.ecodex.connector.message.MessageAttachmentTestFixtures;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorAttachmentAdminController")
@WebMvcTest(ConnectorAttachmentAdminController.class)
public class ConnectorAttachmentAdminControllerTest extends AbstractWebMvcTest {
    @MockitoBean
    private ConnectorListAttachments listAttachments;
    @MockitoBean
    private ConnectorDownloadAttachment downloadAttachment;
    @MockitoBean
    private ConnectorRetrieveAttachment retrieveAttachment;

    @Nested
    @DisplayName("GET (list attachments)")
    class ListAttachments {
        @Test
        void should_return_200_when_retrieving_attachments() {
            var pageResult = new ConnectorPageResult<>(
                List.of(MessageAttachmentTestFixtures.createAttachment()), 1, 1, 1
            );

            when(listAttachments.execute(any())).thenReturn(
                pageResult);

            apiClient.get()
                     .uri(uri -> uri.path("/api/v1/admin/attachments")
                                    .queryParam("page", "0")
                                    .queryParam("size", "20")
                                    .build())
                     .exchange()
                     .expectStatus().isOk()
                     .expectHeader().contentType(MediaType.APPLICATION_JSON)
                     .expectBody(new ParameterizedTypeReference<ConnectorPageResult<ConnectorAttachmentDto>>() { })
                     .value(page -> {
                         assertThat(page.totalElements()).isEqualTo(1);
                         assertThat(page.totalPages()).isEqualTo(1);
                         assertThat(page.size()).isEqualTo(1);
                         assertThat(page.content()).hasSize(1);
                     });
        }
    }

    @Nested
    @DisplayName("GET (download attachment)")
    class DownloadAttachment {
        private static final String IDENTIFIER = "c12f879b-3c9a-4d26-b36c-b6d67a84f0ed_test_attachment";

        @Test
        void should_return_200_when_downloading_the_attachment() {
            when(retrieveAttachment.execute(any()))
                .thenReturn(MessageAttachmentTestFixtures.createAttachment());
            when(downloadAttachment.execute(any())).thenReturn(new byte[1]);

            apiClient.get()
                     .uri("/api/v1/admin/attachments/%s/download".formatted(IDENTIFIER))
                     .exchange()
                     .expectStatus().isOk();
        }

        @Test
        void should_quote_the_filename_and_fall_back_when_the_content_type_is_invalid() {
            var attachment = MessageAttachmentTestFixtures.createAttachment().toBuilder()
                                                          .name("report; filename=evil.exe")
                                                          .contentType("not a media type")
                                                          .build();
            when(retrieveAttachment.execute(any())).thenReturn(attachment);
            when(downloadAttachment.execute(any())).thenReturn(new byte[1]);

            apiClient.get()
                     .uri("/api/v1/admin/attachments/%s/download".formatted(IDENTIFIER))
                     .exchange()
                     .expectStatus().isOk()
                     .expectHeader().contentType(MediaType.APPLICATION_OCTET_STREAM)
                     .expectHeader().value(
                         HttpHeaders.CONTENT_DISPOSITION,
                         disposition -> assertThat(disposition)
                             .doesNotContain("filename=evil.exe;")
                     );
        }

        @Test
        void should_return_404_when_attachment_not_found() {
            doThrow(ConnectorMessageAttachmentNotFoundException.class).when(
                retrieveAttachment).execute(any());

            apiClient.get()
                     .uri("/api/v1/admin/attachments/unknown-id/download")
                     .exchange()
                     .expectStatus().isNotFound()
                     .expectHeader().contentType(MediaType.APPLICATION_JSON);
        }

        @Test
        void should_return_409_when_attachment_is_deleted_from_storage() {
            doThrow(ConnectorMessageAttachmentDeletedException.class)
                .when(retrieveAttachment).execute(any());

            apiClient.get()
                     .uri("/api/v1/admin/attachments/%s/download".formatted(IDENTIFIER))
                     .exchange()
                     .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                     .expectHeader().contentType(MediaType.APPLICATION_JSON);
        }

        @Test
        void should_return_409_when_attachment_is_no_longer_available_in_the_storage() {
            when(retrieveAttachment.execute(any()))
                .thenReturn(MessageAttachmentTestFixtures.createAttachment());
            doThrow(ConnectorMessageAttachmentException.class).when(retrieveAttachment)
                                                              .execute(any());

            apiClient.get()
                     .uri("/api/v1/admin/attachments/%s/download".formatted(IDENTIFIER))
                     .exchange()
                     .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                     .expectHeader().contentType(MediaType.APPLICATION_JSON);
        }
    }
}
