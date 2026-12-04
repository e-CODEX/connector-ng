/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.security.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import eu.europa.esig.dss.model.DSSDocument;
import eu.europa.esig.dss.model.FileDocument;
import eu.europa.esig.dss.model.InMemoryDocument;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("DSSDocumentUtil")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
class DSSDocumentUtilTest {
    @Test
    void should_give_the_content_of_an_in_memory_document_without_copying_it() {
        var content = new byte[] {1, 2, 3};

        assertThat(DSSDocumentUtil.getDocumentData(new InMemoryDocument(content, "a.bin")))
            .isSameAs(content);
    }

    @Test
    void should_read_the_content_of_a_document_which_is_not_in_memory(@TempDir Path directory)
        throws IOException {
        var file = Files.write(directory.resolve("a.bin"), new byte[] {4, 5});

        assertThat(DSSDocumentUtil.getDocumentData(new FileDocument(file.toFile())))
            .containsExactly(4, 5);
    }

    @Test
    void should_give_the_size_of_an_in_memory_document() {
        var document = new InMemoryDocument(new byte[] {1, 2, 3}, "a.bin");

        assertThat(DSSDocumentUtil.size(document)).isEqualTo(3);
    }

    @Test
    void should_give_the_size_of_an_empty_document() {
        assertThat(DSSDocumentUtil.size(new InMemoryDocument(new byte[0], "a.bin"))).isZero();
    }

    @Test
    void should_give_the_size_of_a_document_which_is_not_in_memory(@TempDir Path directory)
        throws IOException {
        var file = Files.write(directory.resolve("a.bin"), new byte[10_000]);

        assertThat(DSSDocumentUtil.size(new FileDocument(file.toFile()))).isEqualTo(10_000);
    }

    @Test
    void should_fail_when_the_content_of_the_document_cannot_be_read() {
        var document = mock(DSSDocument.class);
        when(document.getName()).thenReturn("broken.bin");
        when(document.openStream()).thenReturn(new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("disk failure");
            }
        });

        assertThatThrownBy(() -> DSSDocumentUtil.size(document))
            .isInstanceOf(UncheckedIOException.class)
            .hasMessageContaining("broken.bin")
            .hasCauseInstanceOf(IOException.class);
    }

    @Test
    void should_fail_when_the_document_is_null() {
        assertThatThrownBy(() -> DSSDocumentUtil.size(null))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
