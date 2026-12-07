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
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.ecodex.connector.infrastructure.config.property.filestorage.ConnectorFileStorageProperties;
import eu.ecodex.connector.infrastructure.helper.ConnectorTempFilesHelper;
import jakarta.activation.DataHandler;
import jakarta.activation.DataSource;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("ConnectorSOAPMessageAttachmentHelpers")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
class ConnectorSOAPMessageAttachmentHelpersTest {
    @TempDir
    Path uploadDirectory;

    private ConnectorSOAPMessageAttachmentHelpers helpers;

    @BeforeEach
    void setUp() {
        helpers = new ConnectorSOAPMessageAttachmentHelpers(
            new ConnectorTempFilesHelper(new ConnectorFileStorageProperties(uploadDirectory, null))
        );
    }

    private static DataHandler dataHandler(InputStreamSupplier content) {
        return new DataHandler(new DataSource() {
            @Override
            public InputStream getInputStream() throws IOException {
                return content.get();
            }

            @Override
            public OutputStream getOutputStream() {
                throw new UnsupportedOperationException();
            }

            @Override
            public String getContentType() {
                return "application/pdf";
            }

            @Override
            public String getName() {
                return "attachment";
            }
        });
    }

    @FunctionalInterface
    private interface InputStreamSupplier {
        InputStream get() throws IOException;
    }

    @Test
    void should_write_the_content_of_an_attachment_to_a_temp_file() throws IOException {
        var content = new byte[] {1, 2, 3};

        var tempFile = helpers.dataHandlerToTempFile(
            dataHandler(() -> new ByteArrayInputStream(content)));

        assertThat(Files.readAllBytes(tempFile)).isEqualTo(content);
    }

    @Test
    void should_fail_and_leave_no_file_when_the_content_cannot_be_read() throws IOException {
        var handler = dataHandler(() -> {
            throw new IOException("content cannot be read");
        });

        assertThatThrownBy(() -> helpers.dataHandlerToTempFile(handler))
            .isInstanceOf(IOException.class)
            .hasMessage("content cannot be read");

        try (var files = Files.list(uploadDirectory)) {
            assertThat(files.toList()).isEmpty();
        }
    }
}
