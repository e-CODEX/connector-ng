/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.pmode;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.port.spi.pmode.ConnectorProcessingModePartyRepository;
import eu.ecodex.connector.businessdomain.BusinessDomainIdentifierTestFixtures;
import eu.ecodex.connector.pmode.PartyTestFixtures;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@SuppressWarnings("DataFlowIssue")
@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorListProcessingModePartiesService")
public class ConnectorListProcessingModePartiesServiceTest {
    @Mock
    private ConnectorProcessingModePartyRepository partyRepository;

    @InjectMocks
    private ConnectorListProcessingModePartiesService listProcessingModePartiesService;

    @Test
    void should_return_all_the_parties() {
        when(partyRepository.findAllByBusinessDomainIdentifier(any()))
            .thenReturn(List.of(PartyTestFixtures.createToParty()));

        var parties = listProcessingModePartiesService.execute(BusinessDomainIdentifierTestFixtures.DEFAULT_IDENTIFIER);

        assertThat(parties).isNotNull();
        assertThat(parties).hasSize(1);
    }

    @Test
    void should_fail_when_the_business_domain_identifier_is_null() {
        assertThatThrownBy(() -> listProcessingModePartiesService.execute(null))
            .isInstanceOf(NullPointerException.class);
    }
}
