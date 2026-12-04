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
import org.junit.jupiter.params.provider.NullAndEmptySource;

@DisplayName("ConnectorTruststore")
class ConnectorTruststoreTest {
    private static ConnectorTruststore.ConnectorTruststoreBuilder valid() {
        return ConnectorTruststore.builder()
                                  .filename("truststore.jks")
                                  .content(new byte[]{1})
                                  .password("secret")
                                  .type(KeystoreType.JKS);
    }

    @Test
    void should_be_valid_with_a_type_a_password_and_a_content() {
        assertThat(valid().build().isValid()).isTrue();
    }

    @Test
    void should_not_need_a_file_name_to_be_valid() {
        assertThat(valid().filename(null).build().isValid()).isTrue();
    }

    @Test
    void should_not_be_valid_without_a_type() {
        assertThat(valid().type(null).build().isValid()).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    void should_not_be_valid_without_a_password(String password) {
        assertThat(valid().password(password).build().isValid()).isFalse();
    }

    @Test
    void should_not_be_valid_without_a_content() {
        assertThat(valid().content(null).build().isValid()).isFalse();
        assertThat(valid().content(new byte[0]).build().isValid()).isFalse();
    }
}
