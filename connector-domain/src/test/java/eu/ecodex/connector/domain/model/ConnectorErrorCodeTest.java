/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

@DisplayName("ConnectorErrorCode")
class ConnectorErrorCodeTest {
    @ParameterizedTest
    @CsvSource({
        "EVIDENCE_IGNORED_MESSAGE_ALREADY_REJECTED, E101",
        "EVIDENCE_IGNORED_DUE_DUPLICATE, E102",
        "EVIDENCE_IGNORED_DUE_HIGHER_PRIORITY, E103",
        "LINK_PARTNER_NOT_FOUND, L104",
        "LINK_PARTNER_NOT_ACTIVE, L101"
    })
    void should_keep_the_code_of_each_error(ConnectorErrorCode error, String code) {
        assertThat(error.getCode()).isEqualTo(code);
    }

    @ParameterizedTest
    @EnumSource(ConnectorErrorCode.class)
    void should_describe_each_error(ConnectorErrorCode error) {
        assertThat(error.getDescription()).isNotBlank();
    }

    @Test
    void should_write_the_code_and_the_description_as_text() {
        assertThat(ConnectorErrorCode.LINK_PARTNER_NOT_FOUND).hasToString(
            "{code=L104, description=The requested LinkPartner is not configured}"
        );
    }

    @Test
    void should_use_a_different_code_for_each_error() {
        var codes = java.util.Arrays.stream(ConnectorErrorCode.values())
                                    .map(ConnectorErrorCode::getCode)
                                    .distinct()
                                    .count();

        assertThat(codes).isEqualTo(ConnectorErrorCode.values().length);
    }
}
