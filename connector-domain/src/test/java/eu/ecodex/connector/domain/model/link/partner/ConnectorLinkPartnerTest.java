/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.domain.model.link.partner;

import static org.assertj.core.api.Assertions.assertThat;

import eu.ecodex.connector.domain.model.link.ConnectorConfigurationSource;
import eu.ecodex.connector.domain.model.link.ConnectorLinkMode;
import eu.ecodex.connector.domain.model.link.ConnectorLinkType;
import java.net.URI;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ConnectorLinkPartner")
class ConnectorLinkPartnerTest {
    private final ConnectorLinkPartner partner = ConnectorLinkPartner
        .builder()
        .name(ConnectorLinkPartnerName.builder().name("backend_alice").build())
        .description("description")
        .enabled(true)
        .senderMode(ConnectorLinkMode.PUSH)
        .type(ConnectorLinkType.BACKEND)
        .source(ConnectorConfigurationSource.IMPLEMENTATION)
        .encryptionAlias("alias")
        .certificateDn("cn=alice")
        .pushAddress(URI.create("https://backend.example/push"))
        .build();

    @Test
    void should_write_the_name_the_state_the_mode_and_the_source_as_text() {
        assertThat(partner).hasToString(
            "{name={name=backend_alice}, enabled=true, senderMode=PUSH, source=IMPLEMENTATION}"
        );
    }

    @Test
    void should_not_write_the_certificate_the_alias_or_the_address_as_text() {
        assertThat(partner.toString())
            .doesNotContain("cn=alice")
            .doesNotContain("alias")
            .doesNotContain("backend.example");
    }

    @Test
    void should_write_the_name_of_a_link_partner_name_as_text() {
        assertThat(ConnectorLinkPartnerName.builder().name("backend_alice").build())
            .hasToString("{name=backend_alice}");
    }

    @Test
    void should_be_equal_to_a_partner_with_the_same_values() {
        assertThat(partner.toBuilder().build()).isEqualTo(partner);
        assertThat(partner.toBuilder().enabled(false).build()).isNotEqualTo(partner);
    }
}
