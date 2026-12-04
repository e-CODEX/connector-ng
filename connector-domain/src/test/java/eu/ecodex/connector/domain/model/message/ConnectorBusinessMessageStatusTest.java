/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.domain.model.message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

@SuppressWarnings("DataFlowIssue")
@DisplayName("ConnectorBusinessMessageStatus")
class ConnectorBusinessMessageStatusTest {
    @ParameterizedTest
    @EnumSource(ConnectorBusinessMessageStatus.class)
    void should_find_each_status_by_its_name(ConnectorBusinessMessageStatus status) {
        assertThat(ConnectorBusinessMessageStatus.fromTransportStep(status.name()))
            .isEqualTo(status);
    }

    @ParameterizedTest
    @EnumSource(ConnectorMessageTransportStatus.class)
    void should_have_a_status_for_each_transport_status(ConnectorMessageTransportStatus status) {
        assertThat(ConnectorBusinessMessageStatus.fromTransportStep(status.name()).name())
            .isEqualTo(status.name());
    }

    @ParameterizedTest
    @ValueSource(strings = {"created", "UNKNOWN", "", " "})
    void should_refuse_an_unknown_status(String status) {
        assertThatThrownBy(() -> ConnectorBusinessMessageStatus.fromTransportStep(status))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Illegal transport step: [%s]".formatted(status));
    }

    @Test
    void should_refuse_a_missing_status() {
        assertThatThrownBy(() -> ConnectorBusinessMessageStatus.fromTransportStep(null))
            .isInstanceOf(NullPointerException.class);
    }
}
