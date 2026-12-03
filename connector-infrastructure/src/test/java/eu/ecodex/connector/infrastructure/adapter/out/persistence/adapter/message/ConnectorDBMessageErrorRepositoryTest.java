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
import static org.junit.jupiter.params.provider.Arguments.arguments;

import eu.ecodex.connector.application.exception.message.ConnectorMessageNotFoundException;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageErrorRepository;
import eu.ecodex.connector.domain.model.message.ConnectorMessageError;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.AbstractRepositoryTest;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithMessageAs4Properties;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.message.ConnectorMessageErrorEntity;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

@SuppressWarnings("DataFlowIssue")

@DisplayName("ConnectorMessageErrorRepository")
public class ConnectorDBMessageErrorRepositoryTest extends AbstractRepositoryTest {
    private static final String MESSAGE_ID =
        "7a169fa8-1f0d-4a2c-aade-796b0b02fe58@connector.ecodex.eu";

    @Autowired
    private ConnectorMessageErrorRepository repository;

    private static Arguments npe(String call, Consumer<ConnectorMessageErrorRepository> consumer) {
        return arguments(call, consumer);
    }

    @Nested
    @DisplayName("save")
    class Save {
        @Test
        @WithMessageAs4Properties
        void should_save_the_errors() {
            var savedErrors = repository.save(MESSAGE_ID, errors());
            flushAndClear();

            assertThat(savedErrors).isNotNull();
            assertThat(savedErrors).hasSize(1);
            assertThat(savedErrors.getFirst().label()).isEqualTo("error-label");
        }

        @Test
        @WithMessageAs4Properties
        void should_persist_all_the_error_fields() {
            var savedErrors = repository.save(MESSAGE_ID, errors());
            flushAndClear();

            assertThat(savedErrors).hasSize(1);
            assertThat(savedErrors.getFirst().label()).isEqualTo("error-label");
            assertThat(savedErrors.getFirst().details()).isEqualTo("error-details");
            assertThat(savedErrors.getFirst().source()).isEqualTo("error-source");
        }

        @Test
        @WithMessageAs4Properties
        void should_save_all_the_errors_and_keep_their_order() {
            var errors = List.of(
                error("first-error"),
                error("second-error"),
                error("third-error")
            );

            var savedErrors = repository.save(MESSAGE_ID, errors);
            flushAndClear();

            assertThat(savedErrors)
                .extracting(ConnectorMessageError::label)
                .containsExactly("first-error", "second-error", "third-error");
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorMessageErrorRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }

        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe("save(null, List.of())", repo -> repo.save(null, List.of())),
                npe("save(\"message-identifier\", null)",
                    repo -> repo.save("message-identifier", null)),
                npe("save(null, null)", repo -> repo.save(null, null))
            );
        }

        @Test
        void should_throw_when_the_errors_are_empty() {
            assertThatThrownBy(() -> repository.save("message-identifier", List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @WithMessageAs4Properties
        void should_throw_when_the_errors_are_empty_for_an_existing_message() {
            assertThatThrownBy(() -> repository.save(MESSAGE_ID, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("to domain")
    class ToDomain {
        @Test
        void should_map_all_the_fields_of_the_entity() {
            var entity = ConnectorMessageErrorEntity
                .builder()
                .label("error-label")
                .details("error-details")
                .source("error-source")
                .build();

            var error = ConnectorDBMessageErrorRepository.toDomain(entity);

            assertThat(error).isNotNull();
            assertThat(error.label()).isEqualTo("error-label");
            assertThat(error.details()).isEqualTo("error-details");
            assertThat(error.source()).isEqualTo("error-source");
        }

        @Test
        void should_fail_when_the_entity_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> ConnectorDBMessageErrorRepository.toDomain(null));
        }
    }

    private List<ConnectorMessageError> errors() {
        return List.of(error("error-label"));
    }

    private ConnectorMessageError error(String label) {
        return ConnectorMessageError.builder()
                                    .label(label)
                                    .details("error-details")
                                    .source("error-source")
                                    .build();
    }

    @Nested
    @DisplayName("when the message does not exist")
    class WhenTheMessageDoesNotExist {
        @Test
        @WithMessageAs4Properties
        void should_throw_a_not_found_exception() {
            assertThatThrownBy(() -> repository.save("unknown-message", errors()))
                .isInstanceOf(ConnectorMessageNotFoundException.class)
                .hasMessageContaining("unknown-message");
        }
    }
}
