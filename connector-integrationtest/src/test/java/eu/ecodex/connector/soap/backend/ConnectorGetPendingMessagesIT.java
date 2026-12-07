/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.soap.backend;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.WithTransportSteps;
import eu.ecodex.connector.WithoutDefaultBusinessDomain;
import eu.ecodex.connector.application.port.api.transport.ConnectorSetMessagesTransportStepToPull;
import eu.ecodex.connector.application.port.spi.ConnectorFileStorageProvider;
import eu.ecodex.connector.domain.transition.DomibusConnectorBackendWebService;
import eu.ecodex.connector.domain.transition.EmptyRequestType;
import eu.ecodex.connector.soap.AbstractSoapBackendServiceTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@DisplayName("ConnectorGetPendingMessagesIT SOAP")
@WithoutDefaultBusinessDomain
public class ConnectorGetPendingMessagesIT extends AbstractSoapBackendServiceTest {
    @LocalServerPort
    private int port;
    @MockitoBean
    private ConnectorSetMessagesTransportStepToPull setMessagesTransportStepToDownloadService;
    @MockitoBean
    private ConnectorFileStorageProvider fileStorageProvider;

    private DomibusConnectorBackendWebService soapClient;

    @BeforeEach
    void setUp() {
        soapClient = createClient(port);
    }

    @Test
    @WithTransportSteps
    void should_retrieve_all_pending_messages() {
        doNothing().when(setMessagesTransportStepToDownloadService).execute(any(), any());
        when(fileStorageProvider.findByIdentifier(any())).thenReturn(new byte[3]);

        var response = soapClient.requestMessages(new EmptyRequestType());

        assertThat(response).isNotNull();
        assertThat(response.getMessages()).isNotNull();
        assertThat(response.getMessages().size()).isEqualTo(1);
    }
}
