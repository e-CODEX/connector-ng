/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.ecodex.connector.application.exception.message.ConnectorMessageNotFoundException;
import eu.ecodex.connector.application.exception.pmode.ConnectorProcessingModeServiceNotFoundException;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageAS4PropertiesRepository;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.AbstractRepositoryTest;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithMessage;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithReferenceData;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithReferenceDataAndMessage;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("ConnectorMessageAS4PropertiesRepository")
public class ConnectorDBMessageAS4PropertiesRepositoryTest extends AbstractRepositoryTest {
    @Autowired
    private ConnectorMessageAS4PropertiesRepository repository;

    @SuppressWarnings("DataFlowIssue")
    @Nested
    @DisplayName("save an as4 properties")
    class Save {
        @Test
        @WithReferenceDataAndMessage
        void should_save_message_as4_properties() {
            var message = BusinessMessageTestFixtures
                .createOutboundMessage()
                .toBuilder()
                .identifier("fd2f35e0-1981-4d21-b718-10a802e884b0@connector.ecodex.eu")
                .build();

            var savedProperties = repository.save(message);
            flushAndClear();

            var expected = message.as4Properties();
            assertThat(savedProperties.originalSender()).isEqualTo(expected.originalSender());
            assertThat(savedProperties.finalRecipient()).isEqualTo(expected.finalRecipient());
            assertThat(savedProperties.conversationIdentifier())
                .isEqualTo(expected.conversationIdentifier());
            assertThat(savedProperties.service().name()).isEqualTo(expected.service().name());
            assertThat(savedProperties.action().name()).isEqualTo(expected.action().name());
            assertThat(savedProperties.fromParty().identifier())
                .isEqualTo(expected.fromParty().identifier());
            assertThat(savedProperties.toParty().identifier())
                .isEqualTo(expected.toParty().identifier());
        }

        @Test
        void should_not_save_message_as4_properties_with_null_message() {
            assertThatNullPointerException().isThrownBy(() -> repository.save(null));
        }
    }

    @Nested
    @DisplayName("when a referenced row does not exist")
    class WhenAReferencedRowDoesNotExist {
        @Test
        @WithReferenceData
        void should_throw_a_not_found_exception_when_the_message_is_unknown() {
            var message = BusinessMessageTestFixtures.createOutboundMessage()
                .toBuilder().identifier("unknown@connector.ecodex.eu").build();

            assertThatThrownBy(() -> repository.save(message))
                .isInstanceOf(ConnectorMessageNotFoundException.class)
                .hasMessageContaining("unknown@connector.ecodex.eu");
        }

        @Test
        @WithMessage
        void should_throw_a_not_found_exception_when_the_service_is_unknown() {
            var message = BusinessMessageTestFixtures.createOutboundMessage()
                .toBuilder()
                .identifier("fd2f35e0-1981-4d21-b718-10a802e884b0@connector.ecodex.eu")
                .build();

            assertThatThrownBy(() -> repository.save(message))
                .isInstanceOf(ConnectorProcessingModeServiceNotFoundException.class);
        }
    }
}
