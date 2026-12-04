/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.domain;

import static org.assertj.core.api.Assertions.assertThat;

import eu.ecodex.connector.pmode.ActionTestFixtures;
import eu.ecodex.connector.pmode.ServiceTestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ConnectorDefaults")
class ConnectorDefaultsTest {
    @Test
    void should_keep_the_default_link_partner_names() {
        assertThat(ConnectorDefaults.DEFAULT_BACKEND_NAME).isEqualTo("default_backend");
        assertThat(ConnectorDefaults.DEFAULT_GATEWAY_NAME).isEqualTo("default_gateway");
        assertThat(ConnectorDefaults.DEFAULT_TEST_BACKEND_NAME).isEqualTo("default_test_backend");
    }

    @Test
    void should_keep_the_service_and_the_action_of_the_connector_test_message() {
        assertThat(ConnectorDefaults.DEFAULT_TEST_SERVICE_NAME).isEqualTo("Connector-TEST");
        assertThat(ConnectorDefaults.DEFAULT_TEST_SERVICE_TYPE).isEqualTo("urn:e-codex:services:");
        assertThat(ConnectorDefaults.DEFAULT_TEST_ACTION_NAME).isEqualTo("ConTest_Form");
    }

    @Test
    void should_use_the_test_service_and_action_in_the_test_fixtures() {
        assertThat(ActionTestFixtures.createAction().name())
            .isEqualTo(ConnectorDefaults.DEFAULT_TEST_ACTION_NAME);
        assertThat(ServiceTestFixtures.createService().name())
            .isEqualTo(ConnectorDefaults.DEFAULT_TEST_SERVICE_NAME);
        assertThat(ServiceTestFixtures.createService().type())
            .isEqualTo(ConnectorDefaults.DEFAULT_TEST_SERVICE_TYPE);
    }
}
