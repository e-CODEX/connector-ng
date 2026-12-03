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
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import eu.ecodex.connector.application.exception.message.ConnectorMessageTransportStepNotFoundException;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageTransportStepRepository;
import eu.ecodex.connector.domain.model.filter.ConnectorTransportStepsListFilter;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStep;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStepStatus;
import eu.ecodex.connector.domain.model.paging.ConnectorPageRequest;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.AbstractRepositoryTest;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithMessageAs4Properties;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithTransportStepData;
import eu.ecodex.connector.link.LinkPartnerTestFixtures;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

@SuppressWarnings("DataFlowIssue")
@DisplayName("ConnectorDBMessageTransportStepRepository")
public class ConnectorDBMessageTransportStepRepositoryTest extends AbstractRepositoryTest {
    private static final String STEP_IDENTIFIER =
        "8af8af19-839a-4594-a19d-40d67868474c@connector.ecodex.eu_backend_alice";
    private static final String MESSAGE_IDENTIFIER =
        "7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu";
    private static final String PENDING_STEP_IDENTIFIER =
        "b0f19c4c-ac3e-438c-9951-8e3a5211fed4@connector.ecodex.eu_backend_alice";
    private static final String BACKEND_NAME = LinkPartnerTestFixtures.ALICE_BACKEND_NAME;

    @Autowired
    private ConnectorMessageTransportStepRepository repository;

    private static Arguments npe(String call, Consumer<ConnectorMessageTransportStepRepository> consumer) {
        return arguments(call, consumer);
    }

    private ConnectorMessageTransportStep generateTransportStep() {
        return generateTransportStep(null);
    }

    private ConnectorMessageTransportStep generateTransportStep(
        String transportedMessageIdentifier) {
        return ConnectorMessageTransportStep
            .builder()
            .identifier(STEP_IDENTIFIER)
            .numberOfAttempts(0)
            .linkPartnerName("default_test_backend")
            .transportedMessageIdentifier(transportedMessageIdentifier)
            .status(ConnectorMessageTransportStatus.READY_FOR_PULL)
            .transportedMessage(
                BusinessMessageTestFixtures.createInboundMessage()
                    .toBuilder()
                    .identifier(MESSAGE_IDENTIFIER)
                    .build()
            )
            .build();
    }

    @Nested
    @DisplayName("save a transport step")
    class Save {
        @Test
        void should_throw_when_the_transport_step_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.save(null));
        }

        @Test
        @WithMessageAs4Properties
        void should_create_a_new_transport_step() {
            var transportStep = repository.save(generateTransportStep());
            flushAndClear();

            assertThat(transportStep).isNotNull();
            assertThat(transportStep.identifier()).isEqualTo(STEP_IDENTIFIER);
        }

        @Test
        @WithMessageAs4Properties
        void should_persist_the_transport_step_fields() {
            var transportStep = repository.save(generateTransportStep());
            flushAndClear();

            assertThat(transportStep.numberOfAttempts()).isEqualTo(0);
            assertThat(transportStep.linkPartnerName()).isEqualTo("default_test_backend");
            assertThat(transportStep.status())
                .isEqualTo(ConnectorMessageTransportStatus.READY_FOR_PULL);
        }

        @Test
        @WithMessageAs4Properties
        void should_persist_the_transported_message() {
            var transportStep = repository.save(generateTransportStep());
            flushAndClear();

            assertThat(transportStep.transportedMessage())
                .isNotNull()
                .isInstanceOf(ConnectorBusinessMessage.class);
        }

        @Test
        @WithMessageAs4Properties
        void should_record_the_initial_status_in_the_status_history() {
            var transportStep = repository.save(generateTransportStep());
            flushAndClear();

            assertThat(transportStep.statuses())
                .extracting(ConnectorMessageTransportStepStatus::status)
                .containsExactly(ConnectorMessageTransportStatus.READY_FOR_PULL);
        }

        @Test
        @WithMessageAs4Properties
        void should_make_the_saved_transport_step_findable_by_identifier() {
            repository.save(generateTransportStep());
            flushAndClear();

            var found = repository.findByIdentifier(STEP_IDENTIFIER);

            assertThat(found).isNotNull();
            assertThat(found.identifier()).isEqualTo(STEP_IDENTIFIER);
        }
    }

    @Nested
    @DisplayName("update a transport step")
    class Update {
        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorMessageTransportStepRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }

        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe("update(STEP_IDENTIFIER, null, 2)",
                    repo -> repo.update(STEP_IDENTIFIER, null, 2)),
                npe("update(null, ConnectorMessageTransportStatus.DELIVERED, 2)",
                    repo -> repo.update(null, ConnectorMessageTransportStatus.DELIVERED, 2)),
                npe("update(null, null, 1)", repo -> repo.update(null, null, 1))
            );
        }

        @Test
        void should_throw_when_no_transport_step_matches_the_identifier() {
            assertThatThrownBy(() -> repository.update(
                "unknown-identifier", ConnectorMessageTransportStatus.PULLED, 1))
                .isInstanceOf(ConnectorMessageTransportStepNotFoundException.class)
                .hasMessageContaining("unknown-identifier");
        }

        @Test
        @WithTransportStepData
        void should_update_an_existing_transport_step() {
            var updatedStep = repository.update(
                STEP_IDENTIFIER,
                ConnectorMessageTransportStatus.PULLED,
                2
            );
            flushAndClear();

            assertThat(updatedStep).isNotNull();
            assertThat(updatedStep.identifier()).isEqualTo(STEP_IDENTIFIER);
            assertThat(updatedStep.statuses()).hasSize(2);
        }

        @Test
        @WithTransportStepData
        void should_update_the_status_and_the_number_of_attempts() {
            var updatedStep = repository.update(
                STEP_IDENTIFIER,
                ConnectorMessageTransportStatus.PULLED,
                2
            );
            flushAndClear();

            assertThat(updatedStep.status()).isEqualTo(ConnectorMessageTransportStatus.PULLED);
            assertThat(updatedStep.numberOfAttempts()).isEqualTo(2);
        }

        @Test
        @WithTransportStepData
        void should_add_the_new_status_to_the_status_history() {
            var updatedStep = repository.update(
                STEP_IDENTIFIER,
                ConnectorMessageTransportStatus.PULLED,
                2
            );
            flushAndClear();

            assertThat(updatedStep.statuses())
                .extracting(ConnectorMessageTransportStepStatus::status)
                .contains(ConnectorMessageTransportStatus.PULLED);
        }
    }

    @Nested
    @DisplayName("update the remote system identifier of a transport step")
    class UpdateRemoteSystemIdentifier {
        @Test
        void should_throw_when_an_argument_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.updateRemoteSystemIdentifier(null, "remote-id"));
            assertThatNullPointerException()
                .isThrownBy(() -> repository.updateRemoteSystemIdentifier(STEP_IDENTIFIER, null));
        }

        @Test
        void should_throw_when_no_transport_step_matches_the_identifier() {
            assertThatThrownBy(
                () -> repository.updateRemoteSystemIdentifier("unknown-identifier", "remote-id"))
                .isInstanceOf(ConnectorMessageTransportStepNotFoundException.class)
                .hasMessageContaining("unknown-identifier");
        }

        @Test
        @WithTransportStepData
        void should_set_the_remote_system_identifier_and_keep_the_rest() {
            final var before = repository.findByIdentifier(STEP_IDENTIFIER);

            repository.updateRemoteSystemIdentifier(STEP_IDENTIFIER, "backend-assigned-id");
            flushAndClear();

            var after = repository.findByIdentifier(STEP_IDENTIFIER);
            assertThat(after.remoteSystemIdentifier()).isEqualTo("backend-assigned-id");
            assertThat(after.status()).isEqualTo(before.status());
            assertThat(after.numberOfAttempts()).isEqualTo(before.numberOfAttempts());
            assertThat(repository.findByStepOrMessageOrRemoteSystemIdentifier(
                "backend-assigned-id").identifier()).isEqualTo(STEP_IDENTIFIER);
        }
    }

    @Nested
    @DisplayName("update the status")
    class UpdateStatus {
        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorMessageTransportStepRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }

        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe("updateStatus(null, ConnectorMessageTransportStatus.PULLED)",
                    repo -> repo.updateStatus(null, ConnectorMessageTransportStatus.PULLED)),
                npe("updateStatus(List.of(PENDING_STEP_IDENTIFIER), null)",
                    repo -> repo.updateStatus(List.of(PENDING_STEP_IDENTIFIER), null)),
                npe("updateStatus(null, null)", repo -> repo.updateStatus(null, null))
            );
        }

        @Test
        @WithTransportStepData
        void should_update_the_status() {
            repository.updateStatus(
                List.of(PENDING_STEP_IDENTIFIER),
                ConnectorMessageTransportStatus.PULLED
            );
            flushAndClear();

            var updatedTransportStep = repository.findByIdentifier(PENDING_STEP_IDENTIFIER);

            assertThat(updatedTransportStep).isNotNull();
            assertThat(updatedTransportStep.status())
                .isEqualTo(ConnectorMessageTransportStatus.PULLED);
            assertThat(updatedTransportStep.statuses()).hasSize(2);
        }

        @Test
        @WithTransportStepData
        void should_not_change_the_transport_steps_that_are_not_targeted() {
            var statusBefore = repository.findByIdentifier(STEP_IDENTIFIER).status();

            repository.updateStatus(
                List.of(PENDING_STEP_IDENTIFIER),
                ConnectorMessageTransportStatus.PULLED
            );
            flushAndClear();

            var statusAfter = repository.findByIdentifier(STEP_IDENTIFIER).status();
            assertThat(statusAfter).isEqualTo(statusBefore);
        }
    }

    @Nested
    @DisplayName("find by identifier")
    class FindByIdentifier {
        @Test
        @WithTransportStepData
        void should_find_the_transport_step() {
            var found = repository.findByIdentifier(STEP_IDENTIFIER);

            assertThat(found).isNotNull();
            assertThat(found.identifier()).isEqualTo(STEP_IDENTIFIER);
            assertThat(found.statuses()).isNotEmpty();
            assertThat(found.transportedMessage()).isNotNull();
        }

        @Test
        void should_return_null_when_the_identifier_is_unknown() {
            var found = repository.findByIdentifier("unknown-identifier");

            assertThat(found).isNull();
        }

        @Test
        void should_throw_when_the_identifier_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.findByIdentifier(null));
        }
    }

    @Nested
    @DisplayName("find by step, message or remote system identifier")
    class FindByStepOrMessageOrRemoteSystemIdentifier {
        @Test
        @WithTransportStepData
        void should_find_the_transport_step_by_its_own_identifier() {
            var found = repository.findByStepOrMessageOrRemoteSystemIdentifier(STEP_IDENTIFIER);

            assertThat(found).isNotNull();
            assertThat(found.identifier()).isEqualTo(STEP_IDENTIFIER);
        }

        @Test
        void should_return_null_when_the_identifier_is_unknown() {
            var found = repository.findByStepOrMessageOrRemoteSystemIdentifier(
                "unknown-identifier"
            );

            assertThat(found).isNull();
        }

        @Test
        void should_throw_when_the_identifier_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findByStepOrMessageOrRemoteSystemIdentifier(null));
        }
    }

    @Nested
    @DisplayName("find by transported message identifier")
    class FindByTransportedMessageIdentifier {
        @Test
        @WithTransportStepData
        void should_find_the_transport_step_by_transported_message_identifier() {
            var found = repository.findByTransportedMessageIdentifier(MESSAGE_IDENTIFIER);

            assertThat(found).isNotNull();
            assertThat(found.identifier()).isEqualTo(STEP_IDENTIFIER);
        }

        @Test
        void should_return_null_when_the_identifier_is_unknown() {
            var found = repository.findByTransportedMessageIdentifier(
                "unknown-identifier"
            );

            assertThat(found).isNull();
        }

        @Test
        void should_throw_when_the_identifier_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findByTransportedMessageIdentifier(null));
        }
    }

    @Nested
    @DisplayName("find pending message ids")
    class FindPendingMessagesIds {
        @Test
        void should_throw_when_the_backend_name_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findReadyToDownloadTransportSteps(null));
        }

        @Test
        @WithTransportStepData
        void should_find_the_pending_message_ids() {
            var messagesIds = repository.findReadyToDownloadTransportSteps(BACKEND_NAME);

            assertThat(messagesIds).isNotNull();
            assertThat(messagesIds).hasSize(1);
        }

        @Test
        @WithTransportStepData
        void should_only_return_the_steps_that_are_ready_for_pull() {
            var steps = repository.findReadyToDownloadTransportSteps(BACKEND_NAME);

            assertThat(steps)
                .extracting(ConnectorMessageTransportStep::status)
                .containsOnly(ConnectorMessageTransportStatus.READY_FOR_PULL);
        }

        @Test
        @WithTransportStepData
        void should_return_an_empty_list_when_the_backend_is_unknown() {
            var steps = repository.findReadyToDownloadTransportSteps("unknown_backend");

            assertThat(steps).isEmpty();
        }
    }

    @Nested
    @DisplayName("find ready to download transport step ids")
    class FindReadyToDownloadTransportStepsIds {
        @Test
        void should_throw_when_the_backend_name_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findReadyToDownloadTransportStepsIds(null));
        }

        @Test
        @WithTransportStepData
        void should_return_the_identifiers_of_the_ready_transport_steps() {
            var ids = repository.findReadyToDownloadTransportStepsIds(BACKEND_NAME);
            var expectedIds = repository.findReadyToDownloadTransportSteps(BACKEND_NAME)
                .stream()
                .map(ConnectorMessageTransportStep::identifier)
                .toList();

            assertThat(ids).isNotNull();
            assertThat(ids).containsExactlyInAnyOrderElementsOf(expectedIds);
        }

        @Test
        @WithTransportStepData
        void should_return_an_empty_list_when_the_backend_is_unknown() {
            var ids = repository.findReadyToDownloadTransportStepsIds("unknown_backend");

            assertThat(ids).isEmpty();
        }
    }

    @Nested
    @DisplayName("delete by transported message identifier")
    class DeleteByTransportedMessageIdentifier {
        @Test
        @WithMessageAs4Properties
        void should_delete_the_transport_steps_of_the_message() {
            repository.save(generateTransportStep(MESSAGE_IDENTIFIER));
            flushAndClear();
            assertThat(repository.findByIdentifier(STEP_IDENTIFIER)).isNotNull();

            repository.deleteByTransportedMessageIdentifier(MESSAGE_IDENTIFIER);
            flushAndClear();

            assertThat(repository.findByIdentifier(STEP_IDENTIFIER)).isNull();
        }

        @Test
        @WithTransportStepData
        void should_not_fail_when_the_message_has_no_transport_steps() {
            assertThatCode(() -> repository.deleteByTransportedMessageIdentifier("unknown-message"))
                .doesNotThrowAnyException();
        }

        @Test
        void should_throw_when_the_message_identifier_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.deleteByTransportedMessageIdentifier(null));
        }
    }

    @Nested
    @DisplayName("find by identifier for update")
    class FindByIdentifierForUpdate {
        @Test
        @WithTransportStepData
        void should_find_the_transport_step() {
            var found = repository.findByIdentifierForUpdate(STEP_IDENTIFIER);

            assertThat(found).isNotNull();
            assertThat(found.identifier()).isEqualTo(STEP_IDENTIFIER);
        }

        @Test
        void should_return_null_when_the_identifier_is_unknown() {
            assertThat(repository.findByIdentifierForUpdate("unknown-identifier")).isNull();
        }

        @Test
        void should_throw_when_the_identifier_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findByIdentifierForUpdate(null));
        }
    }

    @Nested
    @DisplayName("find by transported message identifier for update")
    class FindByTransportedMessageIdentifierForUpdate {
        @Test
        @WithTransportStepData
        void should_find_the_transport_step() {
            var found = repository.findByTransportedMessageIdentifierForUpdate(MESSAGE_IDENTIFIER);

            assertThat(found).isNotNull();
            assertThat(found.identifier()).isEqualTo(STEP_IDENTIFIER);
        }

        @Test
        void should_return_null_when_the_identifier_is_unknown() {
            assertThat(repository.findByTransportedMessageIdentifierForUpdate("unknown")).isNull();
        }

        @Test
        void should_throw_when_the_identifier_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findByTransportedMessageIdentifierForUpdate(null));
        }
    }

    @Nested
    @DisplayName("find by step, message or remote system identifier for update")
    class FindByStepOrMessageOrRemoteSystemIdentifierForUpdate {
        @Test
        @WithTransportStepData
        void should_find_the_transport_step_by_its_own_identifier() {
            var found = repository.findByStepOrMessageOrRemoteSystemIdentifierForUpdate(
                STEP_IDENTIFIER
            );

            assertThat(found).isNotNull();
            assertThat(found.identifier()).isEqualTo(STEP_IDENTIFIER);
        }

        @Test
        @WithTransportStepData
        void should_find_the_transport_step_by_the_transported_message_identifier() {
            var found = repository.findByStepOrMessageOrRemoteSystemIdentifierForUpdate(
                MESSAGE_IDENTIFIER
            );

            assertThat(found).isNotNull();
            assertThat(found.identifier()).isEqualTo(STEP_IDENTIFIER);
        }

        @Test
        @WithTransportStepData
        void should_find_the_transport_step_by_the_remote_system_identifier() {
            var found = repository.findByStepOrMessageOrRemoteSystemIdentifierForUpdate(
                "6e3320bb-6724-4387-822c-a2914dba559a"
            );

            assertThat(found).isNotNull();
            assertThat(found.identifier()).isEqualTo(STEP_IDENTIFIER);
        }

        @Test
        void should_return_null_when_the_identifier_is_unknown() {
            assertThat(
                repository.findByStepOrMessageOrRemoteSystemIdentifierForUpdate("unknown")
            ).isNull();
        }

        @Test
        void should_throw_when_the_identifier_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findByStepOrMessageOrRemoteSystemIdentifierForUpdate(null));
        }
    }

    @Nested
    @DisplayName("find all")
    class FindAll {
        private ConnectorTransportStepsListFilter.ConnectorTransportStepsListFilterBuilder filter() {
            return ConnectorTransportStepsListFilter
                .builder()
                .pageRequest(ConnectorPageRequest.builder().page(0).size(20).build());
        }

        @Test
        @WithTransportStepData
        void should_return_the_transport_steps_with_the_paging_metadata() {
            var result = repository.findAll(filter().build());

            assertThat(result.content()).isNotEmpty();
            assertThat(result.totalElements()).isEqualTo(result.content().size());
            assertThat(result.totalPages()).isEqualTo(1);
        }

        @Test
        @WithTransportStepData
        void should_filter_by_link_partner_name() {
            var result = repository.findAll(filter().linkPartnerName(BACKEND_NAME).build());

            assertThat(result.content())
                .isNotEmpty()
                .allSatisfy(step -> assertThat(step.linkPartnerName()).isEqualTo(BACKEND_NAME));
        }

        @Test
        @WithTransportStepData
        void should_filter_by_step_identifier() {
            var result = repository.findAll(
                filter().stepOrMessageOrRemoteSystemIdentifier(STEP_IDENTIFIER).build()
            );

            assertThat(result.content())
                .extracting(ConnectorMessageTransportStep::identifier)
                .containsExactly(STEP_IDENTIFIER);
        }

        @Test
        @WithTransportStepData
        void should_filter_by_status() {
            var result = repository.findAll(
                filter().statuses(List.of(ConnectorMessageTransportStatus.READY_FOR_PULL)).build()
            );

            assertThat(result.content())
                .isNotEmpty()
                .allSatisfy(step -> assertThat(step.status())
                    .isEqualTo(ConnectorMessageTransportStatus.READY_FOR_PULL));
        }

        @Test
        @WithTransportStepData
        void should_return_an_empty_page_when_nothing_matches() {
            var result = repository.findAll(filter().linkPartnerName("unknown_backend").build());

            assertThat(result.content()).isEmpty();
            assertThat(result.totalElements()).isZero();
        }
    }

    @Nested
    @DisplayName("when the stored transported message cannot be read (the step is returned as null)")
    class WhenTheStoredMessageIsInvalid {
        private void storeTransportedMessage(String json) {
            jdbcTemplate.update(
                "UPDATE connector_message_transport_steps SET transported_message = ?"
                    + " WHERE identifier = ?",
                json, STEP_IDENTIFIER);
            flushAndClear();
        }

        @ParameterizedTest
        @ValueSource(strings = {"not json", "{}", "{\"businessContent\": null}"})
        @WithTransportStepData
        void should_return_null_instead_of_failing(String json) {
            storeTransportedMessage(json);

            assertThat(repository.findByIdentifier(STEP_IDENTIFIER)).isNull();
        }

        @Test
        @WithTransportStepData
        void should_return_null_when_looking_the_transport_step_up_for_update() {
            storeTransportedMessage("not json");

            assertThat(repository.findByIdentifierForUpdate(STEP_IDENTIFIER)).isNull();
        }

        @Test
        @WithTransportStepData
        void should_not_fail_when_listing_but_return_null_for_the_unreadable_step() {
            storeTransportedMessage("not json");

            var result = repository.findAll(
                ConnectorTransportStepsListFilter.builder()
                    .pageRequest(ConnectorPageRequest.builder().page(0).size(20).build())
                    .build());

            assertThat(result.content()).containsNull();
            assertThat(result.content()).filteredOn(Objects::nonNull).isNotEmpty();
        }

        @Test
        @WithTransportStepData
        void should_leave_the_other_transport_steps_readable() {
            storeTransportedMessage("not json");

            assertThat(repository.findByIdentifier(PENDING_STEP_IDENTIFIER)).isNotNull();
        }
    }

    @Nested
    @DisplayName("when the database refuses the transport step")
    class WhenTheDatabaseRefusesTheStep {
        @Test
        @WithTransportStepData
        void should_throw_when_the_identifier_is_already_used() {
            assertThatThrownBy(() -> repository.save(generateTransportStep(MESSAGE_IDENTIFIER)))
                .isInstanceOf(DataIntegrityViolationException.class);
        }
    }
}
