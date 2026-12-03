/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.pmode;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Mockito.mock;

import eu.ecodex.connector.application.exception.pmode.ConnectorProcessingModeNotFoundException;
import eu.ecodex.connector.application.port.spi.pmode.ConnectorProcessingModeActionRepository;
import eu.ecodex.connector.businessdomain.BusinessDomainIdentifierTestFixtures;
import eu.ecodex.connector.domain.model.businessdomain.ConnectorBusinessDomainIdentifier;
import eu.ecodex.connector.domain.model.pmode.ConnectorProcessingModeAction;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.AbstractRepositoryTest;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithActionData;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithProcessingModeData;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.pmode.ConnectorProcessingModeActionEntity;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.pmode.ConnectorProcessingModeEntity;
import eu.ecodex.connector.pmode.ActionTestFixtures;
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

@DisplayName("ConnectorActionRepository")
@SuppressWarnings({"checkstyle:MissingJavadocType", "DataFlowIssue", "checkstyle:LineLength"})
public class ConnectorDBProcessingModeActionRepositoryTest extends AbstractRepositoryTest {
    private static final ConnectorBusinessDomainIdentifier DEFAULT_BUSINESS_DOMAIN =
        BusinessDomainIdentifierTestFixtures.createDefaultBusinessDomainIdentifier();

    @Autowired
    private ConnectorProcessingModeActionRepository repository;

    private static Arguments npe(String call, Consumer<ConnectorProcessingModeActionRepository> consumer) {
        return arguments(call, consumer);
    }

    @Nested
    @DisplayName("save all")
    class SaveAll {
        @Test
        @WithProcessingModeData
        void should_save_all_the_actions() {
            var action = ActionTestFixtures.createAction();

            var savedAction = repository.saveAll(List.of(action), DEFAULT_BUSINESS_DOMAIN);
            flushAndClear();

            assertThat(savedAction).isNotNull();
            assertThat(savedAction).hasSize(1);
        }

        @Test
        @WithProcessingModeData
        void should_persist_the_action_name() {
            var action = ActionTestFixtures.createAction();

            var savedActions = repository.saveAll(List.of(action), DEFAULT_BUSINESS_DOMAIN);
            flushAndClear();

            assertThat(savedActions)
                .extracting(ConnectorProcessingModeAction::name)
                .containsExactly(action.name());
        }

        @Test
        @WithProcessingModeData
        void should_return_an_empty_list_when_there_are_no_actions_to_save() {
            var savedActions = repository.saveAll(List.of(), DEFAULT_BUSINESS_DOMAIN);
            flushAndClear();

            assertThat(savedActions).isEmpty();
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorProcessingModeActionRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }

        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe("saveAll(null, DEFAULT_BUSINESS_DOMAIN)",
                    repo -> repo.saveAll(null, DEFAULT_BUSINESS_DOMAIN)),
                npe("saveAll(List.of(ActionTestFixtures.createAction()), null)",
                    repo -> repo.saveAll(List.of(ActionTestFixtures.createAction()), null)),
                npe("saveAll(null, null)", repo -> repo.saveAll(null, null))
            );
        }
    }

    @Nested
    @DisplayName("find by name and business domain")
    class FindByNameAndBusinessDomain {
        @Test
        @WithActionData
        void should_find_the_action() {
            var action =
                repository.findByNameAndBusinessDomain("Test_Form", DEFAULT_BUSINESS_DOMAIN);

            assertThat(action).isNotNull();
            assertThat(action.name()).isEqualTo("Test_Form");
        }

        @Test
        @WithActionData
        void should_return_null_when_the_action_name_is_unknown() {
            var action =
                repository.findByNameAndBusinessDomain(
                    "Test_Form_Unknown",
                    DEFAULT_BUSINESS_DOMAIN
                );

            assertThat(action).isNull();
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorProcessingModeActionRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }

        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe("findByNameAndBusinessDomain(null, DEFAULT_BUSINESS_DOMAIN)",
                    repo -> repo.findByNameAndBusinessDomain(null, DEFAULT_BUSINESS_DOMAIN)),
                npe("findByNameAndBusinessDomain(\"Test_Form\", null)",
                    repo -> repo.findByNameAndBusinessDomain("Test_Form", null)),
                npe("findByNameAndBusinessDomain(null, null)",
                    repo -> repo.findByNameAndBusinessDomain(null, null))
            );
        }
    }

    @Nested
    @DisplayName("find all by business domain identifier")
    class FindAllByBusinessDomainIdentifier {
        @Test
        @WithActionData
        void should_find_all_the_actions() {
            var actions = repository.findAllByBusinessDomainIdentifier(DEFAULT_BUSINESS_DOMAIN);

            assertThat(actions).isNotNull();
            assertThat(actions).hasSize(31);
        }

        @Test
        @WithProcessingModeData
        void should_return_an_empty_list_when_there_are_no_actions() {
            var actions = repository.findAllByBusinessDomainIdentifier(DEFAULT_BUSINESS_DOMAIN);

            assertThat(actions).isEmpty();
        }

        @Test
        @WithActionData
        void should_return_the_actions_sorted_by_name_ascending() {
            var names = repository.findAllByBusinessDomainIdentifier(DEFAULT_BUSINESS_DOMAIN)
                                  .stream()
                                  .map(ConnectorProcessingModeAction::name)
                                  .toList();

            assertThat(names.getFirst()).isEqualTo("BD-009001-ChangeAssistance");
            assertThat(names).containsSubsequence(
                "BD-009001-ChangeAssistance",
                "BD-009001-IssueAssistance",
                "BD-009001-TakeMeasure"
            );
        }

        @Test
        void should_fail_when_the_business_domain_identifier_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findAllByBusinessDomainIdentifier(null));
        }
    }

    @Nested
    @DisplayName("to domain")
    class ToDomain {
        @Test
        void should_return_null_when_the_entity_is_null() {
            assertThat(ConnectorDBProcessingModeActionRepository.toDomain(null)).isNull();
        }

        @Test
        void should_map_the_name_of_the_entity() {
            var entity = ConnectorProcessingModeActionEntity
                .builder()
                .name("Test_Form")
                .build();

            var action = ConnectorDBProcessingModeActionRepository.toDomain(entity);

            assertThat(action).isNotNull();
            assertThat(action.name()).isEqualTo("Test_Form");
        }
    }

    @Nested
    @DisplayName("to entity")
    class ToEntity {
        @Test
        void should_map_the_name_and_the_processing_mode() {
            var processingMode = mock(ConnectorProcessingModeEntity.class);
            var action = ActionTestFixtures.createAction();

            var entity =
                ConnectorDBProcessingModeActionRepository.toEntity(action, processingMode);

            assertThat(entity.getName()).isEqualTo(action.name());
            assertThat(entity.getProcessingMode()).isSameAs(processingMode);
        }
    }

    @Nested
    @DisplayName("when the processing mode does not exist")
    class WhenTheProcessingModeDoesNotExist {
        @Test
        void should_throw_a_not_found_exception_when_saving() {
            var unknown = ConnectorBusinessDomainIdentifier.builder().messageLaneIdentifier("unknown").build();

            assertThatThrownBy(() -> repository.saveAll(List.of(ActionTestFixtures.createAction()), unknown))
                .isInstanceOf(ConnectorProcessingModeNotFoundException.class)
                .hasMessageContaining("unknown");
        }
    }
}
