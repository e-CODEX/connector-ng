/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.security.container;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("ConnectorContainerFileNames")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
class ConnectorContainerFileNamesTest {
    @Test
    void should_leave_room_for_the_uuid_prefix_of_the_identifier() {
        // 36 characters of UUID and an underscore, then the name, within 255 characters
        assertThat(37 + ConnectorContainerFileNames.MAX_LENGTH).isEqualTo(255);
    }

    @ParameterizedTest
    @ValueSource(strings = {"document.pdf", "Form A (1).pdf", "folder/annex.pdf", "é€.txt"})
    void should_accept_a_usable_name(String name) {
        assertThat(ConnectorContainerFileNames.violationOf(name)).isEmpty();
    }

    @Test
    void should_accept_the_longest_name() {
        assertThat(ConnectorContainerFileNames.violationOf(
            "a".repeat(ConnectorContainerFileNames.MAX_LENGTH))).isEmpty();
    }

    @Test
    void should_refuse_a_name_which_is_too_long() {
        assertThat(ConnectorContainerFileNames.violationOf(
            "a".repeat(ConnectorContainerFileNames.MAX_LENGTH + 1)))
            .hasValueSatisfying(violation -> assertThat(violation).contains("longer than"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void should_refuse_a_blank_name(String name) {
        assertThat(ConnectorContainerFileNames.violationOf(name)).hasValue("is blank");
    }

    @ParameterizedTest
    @ValueSource(strings = {"a\nb.txt", "a\rb.txt", "a\u0000b.txt", "a\tb.txt"})
    void should_refuse_a_name_with_a_control_character(String name) {
        assertThat(ConnectorContainerFileNames.violationOf(name))
            .hasValue("contains a control character");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/etc/passwd", "../evil.txt", "a/../../evil.txt", "..\\evil.txt"})
    void should_refuse_a_name_which_is_absolute_or_climbs_out_of_the_container(String name) {
        assertThat(ConnectorContainerFileNames.violationOf(name))
            .hasValue("is absolute or climbs out of the container");
    }
}
