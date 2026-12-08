/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.soap.helper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.FileTestFixtures;
import eu.ecodex.connector.SoapMessageSubmitTestFixtures;
import eu.ecodex.connector.application.port.api.attachment.ConnectorUploadAttachments;
import eu.ecodex.connector.application.port.api.attachment.FileUploadCommand;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageType;
import eu.ecodex.connector.infrastructure.config.property.filestorage.ConnectorFileStorageProperties;
import eu.ecodex.connector.infrastructure.helper.ConnectorTempFilesHelper;
import eu.ecodex.connector.message.MessageAttachmentTestFixtures;
import jakarta.activation.DataHandler;
import jakarta.activation.DataSource;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorSOAPSubmissionUploader")
class ConnectorSOAPSubmissionUploaderTest {
    @TempDir
    Path uploadDirectory;

    @Mock
    private ConnectorUploadAttachments uploadAttachments;

    private ConnectorSOAPSubmissionUploader uploader;

    private static DataHandler content(byte[] bytes, String declaredType) {
        return new DataHandler(new DataSource() {
            @Override
            public InputStream getInputStream() {
                return new ByteArrayInputStream(bytes);
            }

            @Override
            public OutputStream getOutputStream() {
                throw new UnsupportedOperationException();
            }

            @Override
            public String getContentType() {
                return declaredType;
            }

            @Override
            public String getName() {
                return "content";
            }
        });
    }

    @BeforeEach
    void setUp() {
        uploader = new ConnectorSOAPSubmissionUploader(
            uploadAttachments,
            new ConnectorSOAPMessageAttachmentHelpers(
                new ConnectorTempFilesHelper(
                    new ConnectorFileStorageProperties(uploadDirectory, null))
            )
        );
    }

    @Nested
    @DisplayName("uploaded files")
    class Upload {
        @BeforeEach
        void stubUpload() {
            when(uploadAttachments.execute(any())).thenAnswer(invocation -> {
                List<FileUploadCommand> commands = invocation.getArgument(0);

                return commands.stream()
                               .map(command -> MessageAttachmentTestFixtures.createAttachment())
                               .toList();
            });
        }

        private FileUploadCommand uploaded(
            DomibusConnectorMessageType payload, String description) {
            uploader.upload(payload);

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<FileUploadCommand>> captor = ArgumentCaptor.forClass(List.class);
            verify(uploadAttachments).execute(captor.capture());

            return captor.getValue()
                         .stream()
                         .filter(command -> description.equals(command.description()))
                         .findFirst()
                         .orElseThrow();
        }

        private DomibusConnectorMessageType messageWithDocument(DataHandler document) {
            var payload =
                SoapMessageSubmitTestFixtures.createBackendToConnectorMessageWithoutAttachment();
            payload.getMessageContent().getDocument().setDocument(document);

            return payload;
        }

        @Test
        void should_normalise_the_name_of_an_attachment_like_the_other_names() {
            var payload = SoapMessageSubmitTestFixtures.createBackendToConnectorMessage();
            payload.getMessageAttachments().getFirst().setName("folder\\Annex.pdf");

            var command = uploaded(payload, "Registered attachment");

            assertThat(command.filename()).isEqualTo("folder/Annex.pdf");
        }

        @Test
        void should_detect_the_type_of_the_business_document_from_its_content() {
            var pdf = FileTestFixtures.readAsBytes("raw/test-pdf.pdf");

            var command = uploaded(
                messageWithDocument(content(pdf, "text/plain")), "Registered business document");

            assertThat(command.contentType()).isEqualTo("application/pdf");
        }

        @Test
        void should_use_the_declared_type_when_the_content_does_not_tell() {
            var unknown = new byte[]{1, 2, 3, 4, 5, 6, 7, 8};

            var command = uploaded(
                messageWithDocument(content(unknown, "application/X-Custom; charset=binary")),
                "Registered business document"
            );

            assertThat(command.contentType()).isEqualTo("application/x-custom");
        }

        @Test
        void should_fall_back_to_a_generic_type_when_nothing_tells() {
            var unknown = new byte[]{1, 2, 3, 4, 5, 6, 7, 8};

            var command = uploaded(
                messageWithDocument(content(unknown, "application/octet-stream")),
                "Registered business document"
            );

            assertThat(command.contentType()).isEqualTo("application/octet-stream");
        }
    }

    @Nested
    @DisplayName("business content file name")
    class BusinessContentFileName {
        @Test
        void should_keep_the_name_of_the_source() {
            assertThat(ConnectorSOAPSubmissionUploader.businessContentFileName("form.xml"))
                .isEqualTo("form.xml");
        }

        @Test
        void should_keep_only_the_file_name_of_a_path() {
            assertThat(ConnectorSOAPSubmissionUploader.businessContentFileName("dir/sub/form.xml"))
                .isEqualTo("form.xml");
        }

        @Test
        void should_use_a_default_name_when_the_source_has_none() {
            assertThat(ConnectorSOAPSubmissionUploader.businessContentFileName(null))
                .isEqualTo("businessContent.xml");
            assertThat(ConnectorSOAPSubmissionUploader.businessContentFileName(" "))
                .isEqualTo("businessContent.xml");
        }

        @Test
        void should_not_use_the_name_of_a_generated_file() {
            assertThat(ConnectorSOAPSubmissionUploader.businessContentFileName("/tmp/default.tmp"))
                .isEqualTo("businessContent.xml");
        }

        @Test
        void should_not_use_a_name_which_cannot_be_used() {
            assertThat(ConnectorSOAPSubmissionUploader.businessContentFileName(
                "a".repeat(300) + ".xml")).isEqualTo("businessContent.xml");
            assertThat(ConnectorSOAPSubmissionUploader.businessContentFileName("dir/"))
                .isEqualTo("businessContent.xml");
        }
    }
}
