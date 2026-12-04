/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.domain.model.message.evidence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

@DisplayName("EvidenceAction")
class EvidenceActionTest {
    @ParameterizedTest
    @CsvSource({
        "relayREEMDAcceptance, RelayREMMDAcceptanceRejection",
        "relayREEMDRejection, RelayREMMDAcceptanceRejection",
        "relayREMMDFailure, RelayREMMDFailure",
        "delivery, DeliveryNonDeliveryToRecipient",
        "nonDelivery, DeliveryNonDeliveryToRecipient",
        "nonRetrieval, DeliveryNonDeliveryToRecipient",
        "retrieval, RetrievalNonRetrievalToRecipient",
        "submissionAcceptance, SubmissionAcceptanceRejection",
        "submissionRejection, SubmissionAcceptanceRejection"
    })
    void should_map_each_evidence_to_its_as4_action(EvidenceAction evidence, String actionName) {
        assertThat(evidence.getAction().name()).isEqualTo(actionName);
    }

    @ParameterizedTest
    @EnumSource(EvidenceAction.class)
    void should_convert_to_a_processing_mode_action_with_the_name_of_the_as4_action(
        EvidenceAction evidence) {
        var action = evidence.toConnectionAction();

        assertThat(action.name()).isEqualTo(evidence.getAction().name());
    }

    @ParameterizedTest
    @EnumSource(EvidenceAction.class)
    void should_not_define_a_service(EvidenceAction evidence) {
        assertThat(evidence.getService()).isNull();
    }
}
