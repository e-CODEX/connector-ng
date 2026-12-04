/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.domain.model.message.content;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("DetachedSignatureMimeType")
class DetachedSignatureMimeTypeTest {
    @ParameterizedTest
    @CsvSource({
        "BINARY, application/octet-stream",
        "XML, text/xml",
        "PKCS7, application/pkcs7-signature"
    })
    void should_expose_its_mime_type(DetachedSignatureMimeType type, String mimeType) {
        assertThat(type.getMimeType()).isEqualTo(mimeType);
    }

    @ParameterizedTest
    @CsvSource({
        "application/octet-stream, BINARY",
        "text/xml, XML",
        "application/pkcs7-signature, PKCS7",
        "TEXT/XML, XML",
        "Application/PKCS7-Signature, PKCS7"
    })
    void should_find_the_type_of_a_mime_type_whatever_its_case(
        String mimeType, DetachedSignatureMimeType expected) {
        assertThat(DetachedSignatureMimeType.fromMimeType(mimeType)).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void should_default_to_binary_when_the_mime_type_is_missing(String mimeType) {
        assertThat(DetachedSignatureMimeType.fromMimeType(mimeType))
            .isEqualTo(DetachedSignatureMimeType.BINARY);
    }

    @ParameterizedTest
    @ValueSource(strings = {"application/pdf", "text/plain", "xml"})
    void should_refuse_an_unknown_mime_type(String mimeType) {
        assertThatThrownBy(() -> DetachedSignatureMimeType.fromMimeType(mimeType))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Unsupported detached signature MIME type: " + mimeType);
    }
}
