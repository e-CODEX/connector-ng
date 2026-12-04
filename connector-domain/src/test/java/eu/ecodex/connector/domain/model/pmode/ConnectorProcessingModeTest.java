/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.domain.model.pmode;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ConnectorProcessingMode")
class ConnectorProcessingModeTest {
    private static ConnectorProcessingMode.ConnectorProcessingModeBuilder pmode() {
        return ConnectorProcessingMode.builder()
                                      .uuid("uuid-1")
                                      .description("description")
                                      .content("<pmode/>")
                                      .filename("pmode.xml");
    }

    @Test
    void should_treat_missing_parties_services_and_actions_as_empty_sets() {
        var processingMode = pmode().build();

        assertThat(processingMode.parties()).isEmpty();
        assertThat(processingMode.services()).isEmpty();
        assertThat(processingMode.actions()).isEmpty();
    }

    @Test
    void should_keep_the_given_parties_services_and_actions() {
        var party = ConnectorProcessingModeParty.builder().identifier("BL").build();
        var service = ConnectorProcessingModeService.builder().name("service").build();
        var action = ConnectorProcessingModeAction.builder().name("action").build();

        var processingMode = pmode().parties(Set.of(party))
                                    .services(Set.of(service))
                                    .actions(Set.of(action))
                                    .build();

        assertThat(processingMode.parties()).containsExactly(party);
        assertThat(processingMode.services()).containsExactly(service);
        assertThat(processingMode.actions()).containsExactly(action);
    }

    @Test
    void should_write_only_the_uuid_and_the_description_as_text() {
        var processingMode = pmode().content("<secret/>").build();

        assertThat(processingMode).hasToString("{uuid=uuid-1, description=description}");
    }

    @Test
    void should_be_changeable_through_its_builder_without_changing_the_original() {
        var original = pmode().build();

        var changed = original.toBuilder().description("other").build();

        assertThat(original.description()).isEqualTo("description");
        assertThat(changed.description()).isEqualTo("other");
        assertThat(changed.uuid()).isEqualTo("uuid-1");
    }
}
