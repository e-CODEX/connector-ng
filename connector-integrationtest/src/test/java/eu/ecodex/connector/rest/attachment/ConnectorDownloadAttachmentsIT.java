/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.attachment;

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.WithMessageAttachments;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.application.port.spi.ConnectorFileStorageProvider;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice.ErrorResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@DisplayName("ConnectorDownloadAttachmentIT REST")
@WithoutDefaultBusinessDomain
public class ConnectorDownloadAttachmentsIT extends AbstractIntegrationTest {
    @MockitoBean
    private ConnectorFileStorageProvider fileStorageProvider;

    @Test
    @WithMessageAttachments
    @WithUsers
    void should_download_attachments() {
        when(fileStorageProvider.findByIdentifier(any())).thenReturn(new byte[] {1, 2, 3});

        var body = apiClient.get()
            .uri(
                "/api/v1/attachments/d98a621a-4d14-4cfb-be00-0feae9f9b277_fake_file/download")
            .headers(asAdmin())
            .exchange()
            .expectStatus().isOk()
            .expectBody(byte[].class)
            .returnResult()
            .getResponseBody();

        assertThat(body).isNotNull().isNotEmpty();
    }

    @Test
    @WithMessageAttachments
    void should_let_a_backend_download_the_attachment_of_its_own_message() {
        when(fileStorageProvider.findByIdentifier(any())).thenReturn(new byte[] {1, 2, 3});

        var body = apiClient.get()
            .uri(
                "/api/v1/attachments/6aeef356-d580-4b94-a569-250435ac3ec5_fake_file/download")
            .headers(asBackend())
            .exchange()
            .expectStatus().isOk()
            .expectBody(byte[].class)
            .returnResult()
            .getResponseBody();

        assertThat(body).isNotNull().isNotEmpty();
    }

    @Test
    @WithMessageAttachments
    void should_return_404_to_a_backend_for_an_attachment_not_linked_to_a_message() {
        apiClient.get()
            .uri(
                "/api/v1/attachments/d98a621a-4d14-4cfb-be00-0feae9f9b277_fake_file/download")
            .headers(asBackend())
            .exchange()
            .expectStatus().isNotFound();
    }

    @Test
    void should_reject_a_backend_with_an_unknown_api_key() {
        apiClient.get()
            .uri("/api/v1/attachments/any/download")
            .headers(asBackend("unknown-api-key"))
            .exchange()
            .expectStatus().isUnauthorized();
    }

    @Test
    @WithMessageAttachments
    @WithUsers
    void should_failed_when_attachment_is_not_found() {
        apiClient.get()
            .uri("/api/v1/attachments/unknown-id/download")
            .headers(asAdmin())
            .exchange()
            .expectStatus().is4xxClientError()
            .expectBody(ErrorResponse.class)
            .value(response -> {
                assert response != null;
                assertThat(response.status()).isEqualTo(404);
            });
    }

    @Test
    @WithMessageAttachments
    @WithUsers
    void should_failed_when_is_deleted_from_the_storage() {
        apiClient.get()
                 .uri("/api/v1/attachments/f07d1bfd-685a-4fee-b70d-a582cd0711c7_test_attachment/download")
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().is4xxClientError()
                 .expectBody(ErrorResponse.class)
                 .value(response -> {
                     assert response != null;
                     assertThat(response.status()).isEqualTo(409);
                 });
    }

    @Test
    @WithMessageAttachments
    @WithUsers
    void should_failed_when_attachment_is_no_longer_available_in_storage() {
        when(fileStorageProvider.findByIdentifier(any())).thenReturn(null);

        apiClient.get()
            .uri(
                "/api/v1/attachments/d98a621a-4d14-4cfb-be00-0feae9f9b277_fake_file/download")
            .headers(asAdmin())
            .exchange()
            .expectStatus().is4xxClientError()
            .expectBody(ErrorResponse.class)
            .value(response -> {
                assert response != null;
                assertThat(response.status()).isEqualTo(409);
            });
    }
}
