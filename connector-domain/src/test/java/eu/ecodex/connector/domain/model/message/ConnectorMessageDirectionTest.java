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

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@SuppressWarnings("DataFlowIssue")
@DisplayName("ConnectorMessageDirection")
class ConnectorMessageDirectionTest {
    @Test
    void should_go_from_the_backend_to_the_gateway() {
        var direction = ConnectorMessageDirection.BACKEND_TO_GATEWAY;

        assertThat(direction.getSource()).isEqualTo(ConnectorMessageDirectionType.BACKEND);
        assertThat(direction.getTarget()).isEqualTo(ConnectorMessageDirectionType.GATEWAY);
    }

    @Test
    void should_go_from_the_gateway_to_the_backend() {
        var direction = ConnectorMessageDirection.GATEWAY_TO_BACKEND;

        assertThat(direction.getSource()).isEqualTo(ConnectorMessageDirectionType.GATEWAY);
        assertThat(direction.getTarget()).isEqualTo(ConnectorMessageDirectionType.BACKEND);
    }

    @ParameterizedTest
    @EnumSource(ConnectorMessageDirection.class)
    void should_find_a_direction_by_its_source_and_target(ConnectorMessageDirection direction) {
        assertThat(ConnectorMessageDirection.from(direction.getSource(), direction.getTarget()))
            .isEqualTo(direction);
    }

    @ParameterizedTest
    @EnumSource(ConnectorMessageDirectionType.class)
    void should_find_no_direction_between_a_side_and_itself(ConnectorMessageDirectionType side) {
        assertThat(ConnectorMessageDirection.from(side, side)).isNull();
    }

    @Test
    void should_revert_a_direction() {
        assertThat(ConnectorMessageDirection.revert(ConnectorMessageDirection.BACKEND_TO_GATEWAY))
            .isEqualTo(ConnectorMessageDirection.GATEWAY_TO_BACKEND);
        assertThat(ConnectorMessageDirection.revert(ConnectorMessageDirection.GATEWAY_TO_BACKEND))
            .isEqualTo(ConnectorMessageDirection.BACKEND_TO_GATEWAY);
    }

    @ParameterizedTest
    @EnumSource(ConnectorMessageDirection.class)
    void should_get_the_original_direction_by_reverting_twice(
        ConnectorMessageDirection direction) {
        assertThat(ConnectorMessageDirection.revert(ConnectorMessageDirection.revert(direction)))
            .isEqualTo(direction);
    }

    @Test
    void should_not_revert_a_missing_direction() {
        assertThatThrownBy(() -> ConnectorMessageDirection.revert(null))
            .isInstanceOf(NullPointerException.class);
    }
}
