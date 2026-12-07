/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.message.transport;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.port.query.filter.ConnectorTransportStepsListFilter;
import eu.ecodex.connector.application.port.query.paging.ConnectorPageRequest;
import eu.ecodex.connector.application.port.query.paging.ConnectorPageResult;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageTransportStepRepository;
import eu.ecodex.connector.message.TransportStepTestFixtures;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@SuppressWarnings("DataFlowIssue")
@ExtendWith(MockitoExtension.class)
public class ConnectorListTransportStepsServiceTest {
    private static final ConnectorTransportStepsListFilter FILTER =
        ConnectorTransportStepsListFilter.of(
            ConnectorPageRequest.of(0, 20),
            null,
            null,
            null,
            null
        );
    @Mock
    private ConnectorMessageTransportStepRepository transportStepRepository;

    @InjectMocks
    private ConnectorListTransportStepsService listTransportStepsService;

    @Test
    void should_fail_when_the_page_request_is_null() {
        assertThatThrownBy(() -> listTransportStepsService.execute(
            ConnectorTransportStepsListFilter.of(
                null,
                null,
                null,
                null,
                null
            )
        ))
            .isInstanceOf(NullPointerException.class);
    }

    @Test
    void should_return_paginated_transport_steps() {
        var pageResult = ConnectorPageResult.of(
            List.of(TransportStepTestFixtures.createTransportStepWithEvidenceMessage()),
            1,
            0,
            20

        );
        when(transportStepRepository.findAll(FILTER)).thenReturn(pageResult);

        var result = listTransportStepsService.execute(FILTER);

        assertThat(result).isNotNull();
        assertThat(result.content().size()).isEqualTo(1);
    }
}
