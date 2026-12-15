/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.ecodex.connector.FileTestFixtures;
import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentDeletedException;
import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentException;
import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentNotFoundException;
import eu.ecodex.connector.application.port.api.attachment.ConnectorDownloadAttachment;
import eu.ecodex.connector.application.port.api.attachment.ConnectorRetrieveAttachment;
import eu.ecodex.connector.application.port.api.attachment.ConnectorUploadAttachments;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorBackendClientVerifier;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.attachment.ConnectorAttachmentController;
import eu.ecodex.connector.infrastructure.helper.ConnectorTempFilesHelper;
import eu.ecodex.connector.message.MessageAttachmentTestFixtures;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(ConnectorAttachmentController.class)
@DisplayName("ConnectorAttachmentController")
public class ConnectorAttachmentControllerTest extends AbstractWebMvcTest {
    private static final String URL = "/api/v1/attachments/upload";
    private static final String IDENTIFIER =
        "c12f879b-3c9a-4d26-b36c-b6d67a84f0ed_test_attachment";

    @MockitoBean
    private ConnectorUploadAttachments uploadAttachments;
    @MockitoBean
    private ConnectorTempFilesHelper tempFilesHelper;
    @MockitoBean
    private ConnectorDownloadAttachment downloadAttachment;
    @MockitoBean
    private ConnectorRetrieveAttachment retrieveAttachment;
    @MockitoBean
    private ConnectorBackendClientVerifier backendClientVerifier;

    @Test
    void should_return_201_when_uploading_attachments() throws Exception {
        when(uploadAttachments.execute(any()))
            .thenReturn(List.of(MessageAttachmentTestFixtures.createAttachment()));
        when(tempFilesHelper.create(anyString(), anyString()))
            .thenAnswer(invocation -> Files.createTempFile("test-attachment-", ".tmp"));

        mockMvc.perform(multipart(HttpMethod.POST, URL)
                            .file(getAttachment("raw/fake_file.pdf", "fake_file.pdf"))
                            .file(getAttachment("raw/fake_file.txt", "fake_file.txt"))
                            .contentType(MediaType.MULTIPART_FORM_DATA))
               .andExpect(status().isCreated())
               .andExpect(content().contentType(MediaType.APPLICATION_JSON))
               .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void should_not_disclose_the_cause_when_the_upload_fails() throws Exception {
        when(tempFilesHelper.create(anyString(), anyString()))
            .thenThrow(new IOException("No space left on /srv/connector/upload/tmp-123.pdf"));

        mockMvc.perform(multipart(HttpMethod.POST, URL)
                            .file(getAttachment("raw/fake_file.pdf", "fake_file.pdf"))
                            .contentType(MediaType.MULTIPART_FORM_DATA))
               .andExpect(status().isInternalServerError())
               .andExpect(jsonPath("$.message").value("Unable to store the uploaded attachment"))
               .andExpect(content().string(not(containsString("/srv/connector"))));
    }

    @Test
    void should_delete_the_temp_files_already_written_when_a_later_file_fails() throws Exception {
        var written = new ArrayList<Path>();
        when(tempFilesHelper.create(anyString(), anyString()))
            .thenAnswer(invocation -> {
                if (!written.isEmpty()) {
                    throw new IOException("No space left");
                }
                var file = Files.createTempFile("test-attachment-", ".tmp");
                written.add(file);

                return file;
            });

        mockMvc.perform(multipart(HttpMethod.POST, URL)
                            .file(getAttachment("raw/fake_file.pdf", "fake_file.pdf"))
                            .file(getAttachment("raw/fake_file.txt", "fake_file.txt"))
                            .contentType(MediaType.MULTIPART_FORM_DATA))
               .andExpect(status().isInternalServerError());

        assertThat(written).hasSize(1).allSatisfy(file -> assertThat(file).doesNotExist());
        verify(uploadAttachments, never()).execute(any());
    }

    private MockMultipartFile getAttachment(String resourcePath, String filename) {
        return new MockMultipartFile(
            "attachments",
            filename,
            MediaType.APPLICATION_XML_VALUE,
            FileTestFixtures.readAsBytes(resourcePath)
        );
    }

    @Test
    void should_return_200_when_downloading_the_attachment() {
        when(retrieveAttachment.execute(any()))
            .thenReturn(MessageAttachmentTestFixtures.createAttachment());
        when(downloadAttachment.execute(any())).thenReturn(new byte[1]);

        apiClient.get()
                 .uri("/api/v1/attachments/%s/download".formatted(IDENTIFIER))
                 .exchange()
                 .expectStatus().isOk();
    }

    @Test
    void should_only_download_the_attachment_of_the_authenticated_backend() {
        when(backendClientVerifier.findAuthenticatedBackendClient())
            .thenReturn(Optional.of("backend_alice"));
        when(retrieveAttachment.execute(any(), any()))
            .thenReturn(MessageAttachmentTestFixtures.createAttachment());
        when(downloadAttachment.execute(any())).thenReturn(new byte[1]);

        apiClient.get()
                 .uri("/api/v1/attachments/%s/download".formatted(IDENTIFIER))
                 .exchange()
                 .expectStatus().isOk();

        verify(retrieveAttachment).execute(IDENTIFIER, "backend_alice");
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
                 .uri("/api/v1/attachments/%s/download".formatted(IDENTIFIER))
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
                 .uri("/api/v1/attachments/unknown-id/download")
                 .exchange()
                 .expectStatus().isNotFound()
                 .expectHeader().contentType(MediaType.APPLICATION_JSON);
    }

    @Test
    void should_return_409_when_attachment_is_deleted_from_storage() {
        doThrow(ConnectorMessageAttachmentDeletedException.class)
            .when(retrieveAttachment).execute(any());

        apiClient.get()
                 .uri("/api/v1/attachments/%s/download".formatted(IDENTIFIER))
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
                 .uri("/api/v1/attachments/%s/download".formatted(IDENTIFIER))
                 .exchange()
                 .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                 .expectHeader().contentType(MediaType.APPLICATION_JSON);
    }
}
