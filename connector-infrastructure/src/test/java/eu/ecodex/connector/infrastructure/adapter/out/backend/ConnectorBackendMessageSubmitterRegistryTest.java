/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.backend;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.port.spi.message.ConnectorBackendMessageSubmitter;
import eu.ecodex.connector.domain.model.link.ConnectorBackendSubmissionMethod;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartner;
import eu.ecodex.connector.link.LinkPartnerTestFixtures;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ConnectorBackendMessageSubmitterRegistry")
class ConnectorBackendMessageSubmitterRegistryTest {
    private final ConnectorBackendMessageSubmitter soap =
        submitterOf(ConnectorBackendSubmissionMethod.SOAP);
    private final ConnectorBackendMessageSubmitter rest =
        submitterOf(ConnectorBackendSubmissionMethod.REST);

    private static ConnectorBackendMessageSubmitter submitterOf(
        ConnectorBackendSubmissionMethod method) {
        var submitter = mock(ConnectorBackendMessageSubmitter.class);
        when(submitter.method()).thenReturn(method);
        return submitter;
    }

    private ConnectorLinkPartner partner(ConnectorBackendSubmissionMethod method) {
        return LinkPartnerTestFixtures
            .createDefaultBackendLinkPartner()
            .toBuilder()
            .submissionMethod(method)
            .build();
    }

    @Test
    void should_return_the_submitter_of_the_submission_method_of_the_partner() {
        var registry = new ConnectorBackendMessageSubmitterRegistry(List.of(soap, rest));

        assertThat(registry.get(partner(ConnectorBackendSubmissionMethod.REST))).isSameAs(rest);
        assertThat(registry.get(partner(ConnectorBackendSubmissionMethod.SOAP))).isSameAs(soap);
    }

    @Test
    void should_use_soap_when_the_partner_has_no_submission_method() {
        var registry = new ConnectorBackendMessageSubmitterRegistry(List.of(soap, rest));

        assertThat(registry.get(partner(null))).isSameAs(soap);
    }

    @Test
    void should_fail_when_no_submitter_implements_the_submission_method() {
        var registry = new ConnectorBackendMessageSubmitterRegistry(List.of(soap));
        var jmsPartner = partner(ConnectorBackendSubmissionMethod.JMS);

        assertThatThrownBy(() -> registry.get(jmsPartner))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("JMS");
    }

    @Test
    void should_fail_when_two_submitters_implement_the_same_submission_method() {
        var duplicates = List.of(soap, submitterOf(ConnectorBackendSubmissionMethod.SOAP));

        assertThatThrownBy(() -> new ConnectorBackendMessageSubmitterRegistry(duplicates))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("SOAP");
    }
}
