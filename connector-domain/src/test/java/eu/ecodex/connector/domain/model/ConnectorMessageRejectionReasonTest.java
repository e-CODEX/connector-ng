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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("ConnectorMessageRejectionReason")
class ConnectorMessageRejectionReasonTest {
    @ParameterizedTest
    @CsvSource({
        "UNSPECIFIC_PROCESSING_ERROR, E100",
        "OTHER, E100",
        "BACKEND_REJECTION, E200",
        "GW_REJECTION, E201",
        "DELIVERY_EVIDENCE_TIMEOUT, E300",
        "RELAY_REMMD_TIMEOUT, E301",
        "UNREACHABLE, E404"
    })
    void should_keep_the_error_code_sent_to_the_backend(
        ConnectorMessageRejectionReason reason, String errorCode) {
        assertThat(reason.getErrorCode()).isEqualTo(errorCode);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "BACKEND_REJECTION|The connector backend or backend application rejected the message",
        "GW_REJECTION|The gateway or gateway application rejected the message",
        "RELAY_REMMD_TIMEOUT|The maximum wait time for a "
            + "RELAY_REMMD_ACCEPTANCE/RELAY_REMMD_REJECTION evidence has been reached!",
        "DELIVERY_EVIDENCE_TIMEOUT|The maximum wait time for a NON_DELIVERY/DELIVERY evidence "
            + "has been reached!"
    })
    void should_keep_the_description_sent_to_the_backend(
        ConnectorMessageRejectionReason reason, String description) {
        assertThat(reason.getReason()).isEqualTo(description);
    }
}
