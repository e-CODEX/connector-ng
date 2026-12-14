/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("ConnectorActuatorPath")
class ConnectorActuatorPathTest {
    @Test
    void should_default_to_the_actuator_of_spring_boot() {
        assertThat(ConnectorActuatorPath.DEFAULT).isEqualTo("/actuator");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/v1/actuator", "api/v1/actuator", "/api/v1/actuator/",
                            " /api/v1/actuator// "})
    void should_normalize_the_base_path(String basePath) {
        assertThat(ConnectorActuatorPath.normalize(basePath)).isEqualTo("/api/v1/actuator");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/", "//", "   "})
    void should_refuse_the_root_as_the_base_path(String basePath) {
        assertThatThrownBy(() -> ConnectorActuatorPath.normalize(basePath))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("must not be the root");
    }

    @Test
    void should_refuse_a_missing_base_path() {
        assertThatThrownBy(() -> ConnectorActuatorPath.normalize(null))
            .isInstanceOf(IllegalStateException.class);
    }
}
