/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.evidence;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.exception.evidence.ConnectorEvidenceNotFoundException;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageEvidenceRepository;
import eu.ecodex.connector.evidence.EvidenceTestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@SuppressWarnings("DataFlowIssue")
@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorRetrieveEvidenceService")
public class ConnectorRetrieveEvidenceServiceTest {
    private static final String EVIDENCE_UUID = "12345678-1234-1234-1234-123456789012";

    @Mock
    private ConnectorMessageEvidenceRepository evidenceRepository;

    @InjectMocks
    private ConnectorRetrieveEvidenceService evidenceService;

    @Nested
    @DisplayName("when retrieval succeeds")
    class WhenRetrievalSucceeds {
        @Test
        void should_retrieve_the_evidence() {
            when(evidenceRepository.findByUuid(any()))
                .thenReturn(EvidenceTestFixtures.createSubmissionAcceptanceEvidence());

            var evidence = evidenceService.execute(EVIDENCE_UUID);

            assertThat(evidence).isNotNull();
            assertThat(evidence.uuid()).isEqualTo(EVIDENCE_UUID);
        }
    }

    @Nested
    @DisplayName("when retrieval fails")
    class WhenRetrievalFails {
        @Test
        void should_fail_when_the_uuid_is_null() {
            assertThrows(
                NullPointerException.class,
                () -> evidenceService.execute(null)
            );
        }

        @Test
        void should_fail_when_the_evidence_does_not_exist() {
            when(evidenceRepository.findByUuid(any())).thenReturn(null);

            assertThrows(
                ConnectorEvidenceNotFoundException.class,
                () -> evidenceService.execute("non-existing-uuid")
            );
        }
    }
}
