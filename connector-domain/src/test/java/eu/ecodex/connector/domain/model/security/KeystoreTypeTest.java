/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.domain.model.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("KeystoreType")
class KeystoreTypeTest {
    @ParameterizedTest
    @CsvSource({
        "jks, JKS", "keystore, JKS", "p12, PKCS12", "pfx, PKCS12"
    })
    void should_find_the_type_of_an_extension(String extension, KeystoreType expected) {
        assertThat(KeystoreType.fromExtension(extension)).contains(expected);
    }

    @ParameterizedTest
    @CsvSource({
        "JKS, JKS", "P12, PKCS12", "'  Pfx  ', PKCS12", "KeyStore, JKS"
    })
    void should_ignore_the_case_and_the_surrounding_spaces(
        String extension, KeystoreType expected) {
        assertThat(KeystoreType.fromExtension(extension)).contains(expected);
    }

    @ParameterizedTest
    @CsvSource({
        "truststore.jks, JKS", "client.p12, PKCS12", "my.trust.store.PFX, PKCS12",
        ".jks, JKS", "/tmp/dir.with.dots/store.keystore, JKS"
    })
    void should_use_the_text_after_the_last_dot(String fileName, KeystoreType expected) {
        assertThat(KeystoreType.fromFileName(fileName)).contains(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"pem", "jceks", "txt", "jks.bak", ""})
    void should_not_find_the_type_of_an_unknown_extension(String extension) {
        assertThat(KeystoreType.fromExtension(extension)).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    void should_not_find_the_type_of_a_missing_extension_or_file_name(String value) {
        assertThat(KeystoreType.fromExtension(value)).isEmpty();
        assertThat(KeystoreType.fromFileName(value)).isEmpty();
    }

    @Test
    void should_not_find_the_type_of_a_file_without_extension() {
        assertThat(KeystoreType.fromFileName("truststore")).isEmpty();
    }
}
