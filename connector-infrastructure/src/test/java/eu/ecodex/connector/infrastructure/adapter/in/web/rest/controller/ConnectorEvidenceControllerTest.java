/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.exception.evidence.ConnectorEvidenceNotFoundException;
import eu.ecodex.connector.application.port.api.evidence.ConnectorRetrieveEvidence;
import eu.ecodex.connector.evidence.EvidenceTestFixtures;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorBackendClientVerifier;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.evidence.ConnectorEvidenceController;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@WebMvcTest(ConnectorEvidenceController.class)

@DisplayName("ConnectorEvidenceController")
public class ConnectorEvidenceControllerTest extends AbstractWebMvcTest {
    private static final String URL_DOWNLOAD = "/api/v1/evidences/%s/download";
    private static final String EVIDENCE_UUID = "12345678-1234-1234-1234-123456789012";

    @MockitoBean
    private ConnectorRetrieveEvidence downloadEvidence;
    @MockitoBean
    private ConnectorBackendClientVerifier backendClientVerifier;

    @Test
    void should_return_200_with_the_evidence() {
        when(downloadEvidence.execute(any()))
            .thenReturn(EvidenceTestFixtures.createSubmissionAcceptanceEvidence());

        apiClient.get()
                 .uri(URL_DOWNLOAD.formatted(EVIDENCE_UUID))
                 .exchange()
                 .expectStatus().isOk()
                 .expectHeader().contentType(MediaType.APPLICATION_XML);

        verify(downloadEvidence).execute(EVIDENCE_UUID);
    }

    @Test
    void should_only_return_the_evidence_of_the_authenticated_backend() {
        when(backendClientVerifier.findAuthenticatedBackendClient())
            .thenReturn(Optional.of("backend_alice"));
        when(downloadEvidence.execute(any(), any()))
            .thenReturn(EvidenceTestFixtures.createSubmissionAcceptanceEvidence());

        apiClient.get()
                 .uri(URL_DOWNLOAD.formatted(EVIDENCE_UUID))
                 .exchange()
                 .expectStatus().isOk();

        verify(downloadEvidence).execute(EVIDENCE_UUID, "backend_alice");
    }

    @Test
    void should_return_404_when_the_evidence_is_not_found() {
        doThrow(ConnectorEvidenceNotFoundException.class).when(downloadEvidence).execute(any());

        apiClient.get()
                 .uri(URL_DOWNLOAD.formatted("unknown-identifier"))
                 .exchange()
                 .expectStatus().isNotFound()
                 .expectHeader().contentType(MediaType.APPLICATION_JSON);
    }
}
