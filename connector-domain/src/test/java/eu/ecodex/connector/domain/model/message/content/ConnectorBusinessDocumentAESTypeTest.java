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

@DisplayName("ConnectorBusinessDocumentAESType")
class ConnectorBusinessDocumentAESTypeTest {
    @ParameterizedTest
    @CsvSource({
        "AUTHENTICATION_BASED, AUTHENTICATION_BASED",
        "SIGNATURE_BASED, SIGNATURE_BASED",
        "authentication_based, AUTHENTICATION_BASED",
        "Signature_Based, SIGNATURE_BASED"
    })
    void should_find_the_type_by_name_whatever_its_case(
        String type, ConnectorBusinessDocumentAESType expected) {
        assertThat(ConnectorBusinessDocumentAESType.from(type)).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "\t"})
    void should_return_no_type_when_the_type_is_missing(String type) {
        assertThat(ConnectorBusinessDocumentAESType.from(type)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"BASED", "SIGNATURE", "other"})
    void should_refuse_an_unknown_type(String type) {
        assertThatThrownBy(() -> ConnectorBusinessDocumentAESType.from(type))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Unsupported detached signature AES type: " + type);
    }
}
