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

import eu.europa.esig.dss.model.DSSDocument;
import eu.europa.esig.dss.model.InMemoryDocument;
import eu.europa.esig.dss.spi.DSSUtils;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;

/**
 * Utility class for handling {@link DSSDocument} operations.
 */
public class DSSDocumentUtil {
    /**
     * Returns the full content of a {@link DSSDocument} as a byte array.
     *
     * <p>The array of an {@link InMemoryDocument} is returned as it is, without copying it: the
     * caller must not modify it. The content of any other document is read from an
     * {@link InputStream}, which is closed afterward.
     *
     * @param document the DSSDocument to read from (must not be null)
     *
     * @return a byte array containing the full content of the document
     *
     */
    public static byte[] getDocumentData(DSSDocument document) {
        if (document == null) {
            throw new IllegalArgumentException("document must not be null");
        }

        if (document instanceof InMemoryDocument inMemory) {
            return inMemory.getBytes();
        }

        return DSSUtils.toByteArray(document.openStream());
    }

    /**
     * Returns the size in bytes of a {@link DSSDocument}.
     *
     * <p>The size of an {@link InMemoryDocument} is read without copying it. The content of any
     * other document is counted as it is streamed, so it is never held in memory.
     *
     * @param document the document (must not be null)
     *
     * @return the size of the document in bytes
     *
     * @throws IllegalArgumentException if the document is null
     * @throws IllegalStateException    if the size does not fit in an {@code int}
     * @throws UncheckedIOException     if the content of the document cannot be read
     */
    public static int size(DSSDocument document) {
        if (document == null) {
            throw new IllegalArgumentException("document must not be null");
        }

        if (document instanceof InMemoryDocument inMemory) {
            return inMemory.getBytes().length;
        }

        try (var stream = document.openStream()) {
            return Math.toIntExact(stream.transferTo(OutputStream.nullOutputStream()));
        } catch (IOException e) {
            throw new UncheckedIOException(
                "Failed to read the content of the document [%s]".formatted(document.getName()), e
            );
        } catch (ArithmeticException e) {
            throw new IllegalStateException(
                "The document [%s] is too large".formatted(document.getName()), e
            );
        }
    }
}
