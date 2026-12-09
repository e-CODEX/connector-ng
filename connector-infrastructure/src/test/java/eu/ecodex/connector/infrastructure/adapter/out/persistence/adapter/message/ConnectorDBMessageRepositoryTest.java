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

import eu.ecodex.connector.application.exception.message.ConnectorMessageNotFoundException;
import eu.ecodex.connector.application.port.query.filter.ConnectorMessagesListFilter;
import eu.ecodex.connector.application.port.query.paging.ConnectorPageRequest;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageRepository;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessageStatus;
import eu.ecodex.connector.domain.model.message.ConnectorMessageDirection;
import eu.ecodex.connector.fixture.WithFullMessageData;
import eu.ecodex.connector.fixture.WithReferenceData;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.AbstractRepositoryTest;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.repository.message.ConnectorMessageJpaRepository;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.jdbc.Sql;

@SuppressWarnings("DataFlowIssue")

@DisplayName("ConnectorMessageRepository")
public class ConnectorDBMessageRepositoryTest extends AbstractRepositoryTest {
    private static final String MESSAGE_ID = "fd2f35e0-1981-4d21-b718-10a802e884b0@connector"
        + ".ecodex.eu";

    @Autowired
    private ConnectorMessageRepository repository;
    @Autowired
    private ConnectorMessageJpaRepository jpaRepository;

    private static Arguments npe(String call, Consumer<ConnectorMessageRepository> consumer) {
        return arguments(call, consumer);
    }

    @Nested
    @DisplayName("save a message")
    class Save {
        @Test
        void should_fail_when_the_message_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.save(null));
        }

        @Test
        @WithReferenceData
        @Sql({
            "classpath:sql/attachment-pending.sql",
        })
        void should_save_the_message_successfully() {
            var message = BusinessMessageTestFixtures.createOutboundMessage();

            var saved = repository.save(message);
            flushAndClear();

            assertThat(saved).isNotNull();
            assertThat(saved.identifier()).isNotNull();
            assertThat(saved.as4Properties()).isNotNull();
            assertThat(saved.businessContent()).isNotNull();
            assertThat(saved.direction()).isNotNull();
        }
    }

    @Nested
    @DisplayName("update the gateway name")
    class UpdateGatewayName {
        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe(
                    "updateGatewayName(null, \"gateway-name\")",
                    repo -> repo.updateGatewayName(null, "gateway-name")
                ),
                npe(
                    "updateGatewayName(MESSAGE_ID, null)",
                    repo -> repo.updateGatewayName(MESSAGE_ID, null)
                ),
                npe("updateGatewayName(null, null)", repo -> repo.updateGatewayName(null, null))
            );
        }

        @Test
        @WithFullMessageData
        void should_update_the_gateway_name_successfully() {
            var message = jpaRepository.findByIdentifier(MESSAGE_ID);
            assertThat(message).isNotNull();
            assertThat(message.getGatewayName()).isEqualTo("default_gateway");

            var update = repository.updateGatewayName(MESSAGE_ID, "gateway-name");
            flushAndClear();

            assertThat(update).isNotNull();
            assertThat(update.gatewayName()).isEqualTo("gateway-name");
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorMessageRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }
    }

    @Nested
    @DisplayName("update the backend name")
    class UpdateBackendName {
        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe(
                    "updateBackendName(null, \"backend-name\")",
                    repo -> repo.updateBackendName(null, "backend-name")
                ),
                npe(
                    "updateBackendName(MESSAGE_ID, null)",
                    repo -> repo.updateBackendName(MESSAGE_ID, null)
                ),
                npe("updateBackendName(null, null)", repo -> repo.updateBackendName(null, null))
            );
        }

        @Test
        @WithFullMessageData
        void should_update_the_backend_name_successfully() {
            var message = jpaRepository.findByIdentifier(MESSAGE_ID);
            assertThat(message).isNotNull();
            assertThat(message.getGatewayName()).isEqualTo("default_gateway");

            var update = repository.updateBackendName(MESSAGE_ID, "backend-name");
            flushAndClear();

            assertThat(update).isNotNull();
            assertThat(update.backendName()).isEqualTo("backend-name");
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorMessageRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }
    }

    @Nested
    @DisplayName("update the ebms identifier")
    class UpdateEbmsIdentifier {
        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe(
                    "updateEbmsIdentifier(null, \"ebms-identifier\")",
                    repo -> repo.updateEbmsIdentifier(null, "ebms-identifier")
                ),
                npe(
                    "updateEbmsIdentifier(MESSAGE_ID, null)",
                    repo -> repo.updateEbmsIdentifier(MESSAGE_ID, null)
                ),
                npe(
                    "updateEbmsIdentifier(null, null)",
                    repo -> repo.updateEbmsIdentifier(null, null)
                )
            );
        }

        @Test
        @WithFullMessageData
        void should_update_the_ebms_identifier_successfully() {
            var message = jpaRepository.findByIdentifier(MESSAGE_ID);
            assertThat(message).isNotNull();
            assertThat(message.getAs4Properties().getEbmsMessageIdentifier()).isNull();

            var ebmsIdentifier = String.format("%s@%s", UUID.randomUUID(), "connector.ecodex.eu");

            var update = repository.updateEbmsIdentifier(MESSAGE_ID, ebmsIdentifier);
            flushAndClear();

            assertThat(update).isNotNull();
            assertThat(update.as4Properties().ebmsMessageIdentifier()).isEqualTo(ebmsIdentifier);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorMessageRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }
    }

    @Nested
    @DisplayName("set a message as rejected")
    class SetAsRejected {
        @Test
        @WithFullMessageData
        void should_set_the_message_as_rejected_successfully() {
            var message = jpaRepository.findByIdentifier(MESSAGE_ID);
            assertThat(message).isNotNull();
            assertThat(message.getRejectedAt()).isNull();

            var update = repository.setAsRejected(message.getIdentifier());
            flushAndClear();

            assertThat(update).isNotNull();
            assertThat(update.rejectedAt()).isNotNull();
            assertThat(update.status()).isEqualTo(ConnectorBusinessMessageStatus.REJECTED);
        }

        @Test
        void should_fail_if_the_message_identifier_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.setAsRejected(null));
        }
    }

    @Nested
    @DisplayName("set a message as confirmed")
    class SetAsConfirmed {
        @Test
        @WithFullMessageData
        void should_set_the_message_as_confirmed_successfully() {
            var message = jpaRepository.findByIdentifier(MESSAGE_ID);
            assertThat(message).isNotNull();
            assertThat(message.getConfirmedAt()).isNull();

            var update = repository.setAsConfirmed(message.getIdentifier());
            flushAndClear();

            assertThat(update).isNotNull();
            assertThat(update.confirmedAt()).isNotNull();
            assertThat(update.status()).isEqualTo(ConnectorBusinessMessageStatus.CONFIRMED);
        }

        @Test
        void should_fail_if_the_message_identifier_is_null() {
            // NOTE: original called setAsRejected(null) here — fixed to setAsConfirmed(null)
            assertThatNullPointerException().isThrownBy(() -> repository.setAsConfirmed(null));
        }
    }

    @Nested
    @DisplayName("set as deleted")
    class SetAsDeleted {
        @Test
        @WithFullMessageData
        void should_set_the_deletion_date_on_the_message() {
            repository.setAsDeleted(MESSAGE_ID);
            flushAndClear();

            assertThat(deletedAtOfMessage()).isNotNull();
        }

        @Test
        @WithFullMessageData
        void should_keep_the_original_deletion_date_when_called_twice() {
            repository.setAsDeleted(MESSAGE_ID);
            flushAndClear();
            var first = deletedAtOfMessage();

            repository.setAsDeleted(MESSAGE_ID);
            flushAndClear();

            assertThat(deletedAtOfMessage()).isEqualTo(first);
        }

        @Test
        void should_do_nothing_when_the_message_does_not_exist() {
            assertThatCode(() -> repository.setAsDeleted("unknown"))
                .doesNotThrowAnyException();
        }

        private Instant deletedAtOfMessage() {
            var timestamp = jdbcTemplate.queryForObject(
                "SELECT deleted_at FROM connector_messages WHERE identifier = ?",
                Timestamp.class,
                MESSAGE_ID
            );
            return timestamp == null ? null : timestamp.toInstant();
        }
    }

    @Nested
    @DisplayName("update status if current in")
    class UpdateStatusIfCurrentIn {
        @Test
        @WithFullMessageData
        void should_update_the_status_when_the_current_status_is_allowed() {
            var current = jpaRepository.findByIdentifier(MESSAGE_ID).getStatus();

            var updated = repository.updateStatusIfCurrentIn(
                MESSAGE_ID,
                ConnectorBusinessMessageStatus.SUBMITTED,
                EnumSet.of(current)
            );
            flushAndClear();

            assertThat(updated).isTrue();
            assertThat(jpaRepository.findByIdentifier(MESSAGE_ID).getStatus())
                .isEqualTo(ConnectorBusinessMessageStatus.SUBMITTED);
        }

        @Test
        @WithFullMessageData
        void should_not_move_back_a_message_which_is_already_confirmed() {
            repository.setAsConfirmed(MESSAGE_ID);
            flushAndClear();

            var updated = repository.updateStatusIfCurrentIn(
                MESSAGE_ID,
                ConnectorBusinessMessageStatus.SUBMITTED,
                EnumSet.of(
                    ConnectorBusinessMessageStatus.CREATED,
                    ConnectorBusinessMessageStatus.SUBMITTED
                )
            );
            flushAndClear();

            assertThat(updated).isFalse();
            var message = jpaRepository.findByIdentifier(MESSAGE_ID);
            assertThat(message.getStatus()).isEqualTo(ConnectorBusinessMessageStatus.CONFIRMED);
            assertThat(message.getConfirmedAt()).isNotNull();
        }

        @Test
        void should_return_false_when_the_message_does_not_exist() {
            assertThat(repository.updateStatusIfCurrentIn(
                "unknown",
                ConnectorBusinessMessageStatus.SUBMITTED,
                EnumSet.of(ConnectorBusinessMessageStatus.CREATED)
            )).isFalse();
        }

        @Test
        void should_return_false_when_no_current_status_is_allowed() {
            assertThat(repository.updateStatusIfCurrentIn(
                MESSAGE_ID,
                ConnectorBusinessMessageStatus.SUBMITTED,
                EnumSet.noneOf(ConnectorBusinessMessageStatus.class)
            )).isFalse();
        }

        @Test
        void should_fail_when_an_argument_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository
                .updateStatusIfCurrentIn(null, ConnectorBusinessMessageStatus.SUBMITTED,
                    EnumSet.of(ConnectorBusinessMessageStatus.CREATED)));
        }
    }

    @Nested
    @DisplayName("set delivered to link partner at")
    class SetDeliveredToLinkPartnerAt {
        @Test
        @WithFullMessageData
        void should_set_the_delivered_to_link_partner_timestamp_successfully() {
            var message = jpaRepository.findByIdentifier(MESSAGE_ID);
            assertThat(message).isNotNull();
            assertThat(message.getDeliveredToLinkPartnerAt()).isNull();

            var update = repository.setDeliveredToLinkPartnerAt(message.getIdentifier());
            flushAndClear();

            assertThat(update).isNotNull();
            assertThat(update.deliveredToLinkPartnerAt()).isNotNull();
        }

        @Test
        @WithFullMessageData
        void should_not_change_the_status_of_the_message() {
            var message = jpaRepository.findByIdentifier(MESSAGE_ID);
            assertThat(message).isNotNull();
            var status = message.getStatus();

            var update = repository.setDeliveredToLinkPartnerAt(message.getIdentifier());
            flushAndClear();

            assertThat(update.status()).isEqualTo(status);
        }

        @Test
        void should_fail_if_the_message_identifier_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.setDeliveredToLinkPartnerAt(null));
        }
    }

    @Nested
    @DisplayName("find by conversation identifier")
    class FindByConversationIdentifier {
        @Test
        @WithFullMessageData
        void should_find_the_matching_messages() {
            var messages = repository.findByConversationIdentifier(
                "5abe51ce-e94a-4df6-8b77-41b10bc47da7");

            assertThat(messages).isNotNull();
            assertThat(messages).hasSize(1);
        }

        @Test
        void should_return_an_empty_list_when_the_conversation_identifier_is_unknown() {
            var messages = repository.findByConversationIdentifier(
                "unknown-conversation-identifier");

            assertThat(messages).isNotNull();
            assertThat(messages).isEmpty();
        }

        @Test
        void should_fail_if_the_conversation_identifier_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findByConversationIdentifier(null));
        }
    }

    @Nested
    @DisplayName("find all unresolved")
    class FindAllUnresolved {
        private static final String CONFIRMED_IDENTIFIER =
            "fd2f35e0-1981-4d21-b718-10a802e884b0@connector.ecodex.eu";
        private static final String REJECTED_IDENTIFIER =
            "7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu";

        @Test
        @WithFullMessageData
        void should_return_the_unresolved_messages_created_before_the_threshold() {
            var threshold = Instant.now().plus(Duration.ofDays(1));

            var messages = repository.findAllUnresolved(threshold);

            assertThat(messages)
                .extracting(ConnectorBusinessMessage::identifier)
                .containsExactlyInAnyOrder(
                    "fd2f35e0-1981-4d21-b718-10a802e884b0@connector.ecodex.eu",
                    "7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu",
                    "7a169fa8-1f0d-4a2c-aade-796b0b02fe58@connector.ecodex.eu",
                    "3fae4358-7cc9-4929-a17b-4432cbb8b9cc@connector.ecodex.eu"
                );
        }

        @Test
        @WithFullMessageData
        void should_not_return_the_messages_created_after_the_threshold() {
            var threshold = Instant.now().minus(Duration.ofDays(1));

            var messages = repository.findAllUnresolved(threshold);

            assertThat(messages).isEmpty();
        }

        @Test
        @WithFullMessageData
        void should_not_return_a_confirmed_message() {
            var threshold = Instant.now().plus(Duration.ofDays(1));
            repository.setAsConfirmed(CONFIRMED_IDENTIFIER);
            flushAndClear();

            var messages = repository.findAllUnresolved(threshold);

            assertThat(messages)
                .extracting(ConnectorBusinessMessage::identifier)
                .hasSize(3)
                .doesNotContain(CONFIRMED_IDENTIFIER);
        }

        @Test
        @WithFullMessageData
        void should_not_return_a_rejected_message() {
            var threshold = Instant.now().plus(Duration.ofDays(1));
            repository.setAsRejected(REJECTED_IDENTIFIER);
            flushAndClear();

            var messages = repository.findAllUnresolved(threshold);

            assertThat(messages)
                .extracting(ConnectorBusinessMessage::identifier)
                .hasSize(3)
                .doesNotContain(REJECTED_IDENTIFIER);
        }

        @Test
        @WithFullMessageData
        void should_return_no_message_when_all_the_messages_are_resolved() {
            repository.setAsConfirmed(CONFIRMED_IDENTIFIER);
            repository.setAsRejected(REJECTED_IDENTIFIER);
            repository.setAsConfirmed("7a169fa8-1f0d-4a2c-aade-796b0b02fe58@connector.ecodex.eu");
            repository.setAsRejected("3fae4358-7cc9-4929-a17b-4432cbb8b9cc@connector.ecodex.eu");
            flushAndClear();
            var threshold = Instant.now().plus(Duration.ofDays(1));

            var messages = repository.findAllUnresolved(threshold);

            assertThat(messages).isEmpty();
        }

        @Test
        void should_return_an_empty_list_when_there_is_no_message() {
            var messages = repository.findAllUnresolved(Instant.now().plus(Duration.ofDays(1)));

            assertThat(messages).isEmpty();
        }

        @Test
        void should_fail_if_the_threshold_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findAllUnresolved(null));
        }
    }

    @Nested
    @DisplayName("find all by identifiers")
    class FindAllByIdentifier {
        @Test
        @WithFullMessageData
        void should_find_the_matching_messages() {
            var messages = repository.findAllByIdentifier(
                List.of("7a169fa8-1f0d-4a2c-aade-796b0b02fe58@connector.ecodex.eu")
            );

            assertThat(messages).isNotNull();
            assertThat(messages).hasSize(1);
        }

        @Test
        void should_fail_if_the_identifiers_are_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.findAllByIdentifier(null));
        }
    }

    @Nested
    @DisplayName("find by identifier")
    class FindByIdentifier {
        @Test
        @WithFullMessageData
        void should_find_the_message_with_its_attachments_and_evidences() {
            var message = repository.findByIdentifier(
                "7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu");

            assertThat(message).isNotNull();
            assertThat(message.identifier()).isEqualTo(
                "7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu");
            assertThat(message.direction()).isEqualTo(ConnectorMessageDirection.GATEWAY_TO_BACKEND);
            assertThat(message.attachments()).isNotEmpty();
            assertThat(message.evidences()).isNotEmpty();
            assertThat(message.errors()).isEmpty();
        }

        @Test
        void should_return_null_when_the_identifier_is_unknown() {
            var message = repository.findByIdentifier("unknown-identifier");
            assertThat(message).isNull();
        }

        @Test
        void should_fail_if_the_identifier_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.findByIdentifier(null));
        }
    }

    @Nested
    @DisplayName("find referenced business message")
    class FindReferencedBusinessMessage {
        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe(
                    "findReferencedBusinessMessage(null, direction)",
                    repo -> repo.findReferencedBusinessMessage(
                        null, ConnectorMessageDirection.BACKEND_TO_GATEWAY)
                ),
                npe(
                    "findReferencedBusinessMessage(identifier, null)",
                    repo -> repo.findReferencedBusinessMessage("message-identifier", null)
                ),
                npe(
                    "findReferencedBusinessMessage(null, null)",
                    repo -> repo.findReferencedBusinessMessage(null, null)
                )
            );
        }

        @Test
        @WithFullMessageData
        void should_return_the_referenced_business_message_using_backend_identifier() {
            var message = repository.findReferencedBusinessMessage(
                "1f30e203-f89c-4568-a076-469c4f8b35a5",
                ConnectorMessageDirection.BACKEND_TO_GATEWAY
            );

            assertThat(message).isNotNull();
            assertThat(message.backendMessageIdentifier()).isEqualTo(
                "1f30e203-f89c-4568-a076-469c4f8b35a5");
        }

        @Test
        @WithFullMessageData
        void should_return_the_referenced_business_message_using_ebms_identifier() {
            var message = repository.findReferencedBusinessMessage(
                "25873d6d-cfa8-4983-b39a-ffe38860872e@connector.ecodex.eu",
                ConnectorMessageDirection.BACKEND_TO_GATEWAY
            );

            assertThat(message).isNotNull();
            assertThat(message.as4Properties().ebmsMessageIdentifier()).isEqualTo(
                "25873d6d-cfa8-4983-b39a-ffe38860872e@connector.ecodex.eu");
        }

        @Test
        @WithFullMessageData
        void should_return_the_referenced_business_message_using_connector_identifier() {
            var message = repository.findReferencedBusinessMessage(
                "7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu",
                ConnectorMessageDirection.BACKEND_TO_GATEWAY
            );

            assertThat(message).isNotNull();
            assertThat(message.identifier()).isEqualTo(
                "7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu");
        }

        @Test
        @WithFullMessageData
        void should_return_null_if_the_referenced_business_message_is_not_found() {
            var message = repository.findReferencedBusinessMessage(
                "non-existing-message@connector.ecodex.eu",
                ConnectorMessageDirection.BACKEND_TO_GATEWAY
            );

            assertThat(message).isNull();
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorMessageRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }
    }

    @Nested
    @DisplayName("update the backend identifier")
    class UpdateBackendIdentifier {
        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe(
                    "updateBackendIdentifier(null, \"backend-identifier\")",
                    repo -> repo.updateBackendIdentifier(null, "backend-identifier")
                ),
                npe(
                    "updateBackendIdentifier(\"message-identifier\", null)",
                    repo -> repo.updateBackendIdentifier("message-identifier", null)
                ),
                npe(
                    "updateBackendIdentifier(null, null)",
                    repo -> repo.updateBackendIdentifier(null, null)
                )
            );
        }

        @Test
        @WithFullMessageData
        void should_update_the_backend_identifier_successfully() {
            var message = repository.updateBackendIdentifier(
                "7a169fa8-1f0d-4a2c-aade-796b0b02fe58@connector.ecodex.eu", "backend-identifier"
            );
            flushAndClear();

            assertThat(message).isNotNull();
            assertThat(message.backendMessageIdentifier()).isEqualTo("backend-identifier");
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorMessageRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }
    }

    @Nested
    @DisplayName("delete by identifier")
    class DeleteByIdentifier {
        private static final String OTHER_MESSAGE_ID =
            "7a169fa8-1f0d-4a2c-aade-796b0b02fe58@connector.ecodex.eu";

        private int countMessages() {
            return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM connector_messages WHERE identifier = ?",
                Integer.class,
                ConnectorDBMessageRepositoryTest.MESSAGE_ID
            );
        }

        private int countAllMessages() {
            return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM connector_messages",
                Integer.class
            );
        }

        private int countRowsOfMessage() {
            return jdbcTemplate.queryForObject(
                """
                    SELECT COUNT(*) FROM %s t
                      JOIN connector_messages m ON t.message_id = m.id
                     WHERE m.identifier = ?
                    """.formatted("connector_message_as4_properties"),
                Integer.class,
                ConnectorDBMessageRepositoryTest.MESSAGE_ID
            );
        }

        private void deleteAndFlush() {
            repository.deleteByIdentifier(ConnectorDBMessageRepositoryTest.MESSAGE_ID);
            entityManager.flush();
        }

        @Test
        @WithFullMessageData
        void should_delete_the_message() {
            assertThat(countMessages()).isEqualTo(1);

            deleteAndFlush();

            assertThat(countMessages()).isZero();
            assertThat(repository.findByIdentifier(MESSAGE_ID)).isNull();
        }

        @Test
        @WithFullMessageData
        void should_delete_the_as4_properties_of_the_message() {
            assertThat(countRowsOfMessage())
                .isEqualTo(1);

            deleteAndFlush();

            var remaining = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM connector_message_as4_properties",
                Integer.class
            );
            assertThat(remaining).isEqualTo(3);
        }

        @Test
        @WithFullMessageData
        void should_delete_the_business_content_of_the_message() {
            var before = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM connector_message_business_contents",
                Integer.class
            );

            repository.deleteByIdentifier(MESSAGE_ID);
            flushAndClear();

            var after = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM connector_message_business_contents",
                Integer.class
            );
            assertThat(after).isEqualTo(before - 1);
        }

        @Test
        @WithFullMessageData
        void should_not_delete_the_other_messages() {
            var before = countAllMessages();

            deleteAndFlush();

            assertThat(countAllMessages()).isEqualTo(before - 1);
            assertThat(repository.findByIdentifier(OTHER_MESSAGE_ID)).isNotNull();
        }

        @Test
        @WithFullMessageData
        void should_be_idempotent_when_called_twice() {
            repository.deleteByIdentifier(MESSAGE_ID);
            flushAndClear();

            assertThatCode(() -> repository.deleteByIdentifier(MESSAGE_ID))
                .doesNotThrowAnyException();
            assertThat(countMessages()).isZero();
        }

        @Test
        @WithFullMessageData
        void should_do_nothing_when_the_message_does_not_exist() {
            var before = countAllMessages();

            assertThatCode(() -> repository.deleteByIdentifier("unknown@connector.ecodex.eu"))
                .doesNotThrowAnyException();

            assertThat(countAllMessages()).isEqualTo(before);
        }

        @Test
        void should_fail_if_the_message_identifier_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.deleteByIdentifier(null));
        }
    }

    @Nested
    @DisplayName("update status")
    class UpdateStatus {
        @Test
        @WithFullMessageData
        void should_update_the_status_of_the_message() {
            var updated = repository.updateStatus(
                "fd2f35e0-1981-4d21-b718-10a802e884b0@connector.ecodex.eu",
                ConnectorBusinessMessageStatus.CONFIRMED
            );
            flushAndClear();

            assertThat(updated.status()).isEqualTo(ConnectorBusinessMessageStatus.CONFIRMED);
            assertThat(
                repository.findByIdentifier(updated.identifier()).status()
            ).isEqualTo(ConnectorBusinessMessageStatus.CONFIRMED);
        }

        @Test
        void should_throw_when_an_argument_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.updateStatus(
                    null,
                    ConnectorBusinessMessageStatus.CONFIRMED
                ));
            assertThatNullPointerException()
                .isThrownBy(() -> repository.updateStatus("identifier", null));
        }
    }

    @Nested
    @DisplayName("find all")
    class FindAll {
        private ConnectorPageRequest page() {
            return ConnectorPageRequest.builder().page(0).size(20).build();
        }

        @Test
        @WithFullMessageData
        void should_return_all_the_messages_with_the_paging_metadata() {
            var result = repository.findAll(ConnectorMessagesListFilter.of(page()));

            assertThat(result.content()).isNotEmpty();
            assertThat(result.totalElements()).isEqualTo(result.content().size());
            assertThat(result.totalPages()).isEqualTo(1);
        }

        @Test
        @WithFullMessageData
        void should_filter_by_direction() {
            var result = repository.findAll(ConnectorMessagesListFilter.builder()
                                                                       .pageRequest(page())
                                                                       .direction(
                                                                           ConnectorMessageDirection.BACKEND_TO_GATEWAY)
                                                                       .build());

            assertThat(result.content())
                .isNotEmpty()
                .allSatisfy(message -> assertThat(message.direction())
                    .isEqualTo(ConnectorMessageDirection.BACKEND_TO_GATEWAY));
        }

        @Test
        @WithFullMessageData
        void should_filter_by_identifier() {
            var identifier = "7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu";

            var result = repository.findAll(ConnectorMessagesListFilter.builder()
                                                                       .pageRequest(page())
                                                                       .identifier(identifier)
                                                                       .build());

            assertThat(result.content())
                .extracting(ConnectorBusinessMessage::identifier)
                .containsExactly(identifier);
        }

        @Test
        @WithFullMessageData
        void should_return_an_empty_page_when_nothing_matches() {
            var result = repository.findAll(ConnectorMessagesListFilter.builder()
                                                                       .pageRequest(page())
                                                                       .backendName(
                                                                           "unknown_backend")
                                                                       .build());

            assertThat(result.content()).isEmpty();
            assertThat(result.totalElements()).isZero();
        }

        @Test
        void should_throw_when_the_filter_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.findAll(null));
        }
    }

    @Nested
    @DisplayName("find by EBMS message identifier and direction")
    class FindByEbmsMessageIdentifierAndDirection {
        @Test
        @WithFullMessageData
        void should_find_the_message() {
            var found = repository.findByEbmsMessageIdentifierAndDirection(
                "25873d6d-cfa8-4983-b39a-ffe38860872e@connector.ecodex.eu",
                ConnectorMessageDirection.GATEWAY_TO_BACKEND
            );

            assertThat(found).isNotNull();
            assertThat(found.direction()).isEqualTo(ConnectorMessageDirection.GATEWAY_TO_BACKEND);
        }

        @Test
        @WithFullMessageData
        void should_return_null_when_the_direction_does_not_match() {
            var found = repository.findByEbmsMessageIdentifierAndDirection(
                "25873d6d-cfa8-4983-b39a-ffe38860872e@connector.ecodex.eu",
                ConnectorMessageDirection.BACKEND_TO_GATEWAY
            );

            assertThat(found).isNull();
        }

        @Test
        @WithFullMessageData
        void should_return_null_when_the_identifier_is_unknown() {
            assertThat(repository.findByEbmsMessageIdentifierAndDirection(
                "unknown@connector.ecodex.eu", ConnectorMessageDirection.GATEWAY_TO_BACKEND
            )).isNull();
        }

        @Test
        void should_throw_when_an_argument_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findByEbmsMessageIdentifierAndDirection(
                    null,
                    ConnectorMessageDirection.GATEWAY_TO_BACKEND
                ));
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findByEbmsMessageIdentifierAndDirection("id", null));
        }
    }

    @Nested
    @DisplayName("when the message does not exist")
    class WhenTheMessageDoesNotExist {
        private static final String UNKNOWN = "unknown@connector.ecodex.eu";

        static Stream<Arguments> mutations() {
            return Stream.of(
                arguments(
                    "updateGatewayName",
                    (Consumer<ConnectorMessageRepository>) repo -> repo.updateGatewayName(
                        UNKNOWN,
                        "gateway"
                    )
                ),
                arguments(
                    "updateBackendName",
                    (Consumer<ConnectorMessageRepository>) repo -> repo.updateBackendName(
                        UNKNOWN,
                        "backend"
                    )
                ),
                arguments(
                    "updateEbmsIdentifier",
                    (Consumer<ConnectorMessageRepository>) repo -> repo.updateEbmsIdentifier(
                        UNKNOWN,
                        "ebms"
                    )
                ),
                arguments(
                    "updateBackendIdentifier",
                    (Consumer<ConnectorMessageRepository>) repo -> repo.updateBackendIdentifier(
                        UNKNOWN,
                        "id"
                    )
                ),
                arguments(
                    "updateStatus",
                    (Consumer<ConnectorMessageRepository>) repo -> repo.updateStatus(
                        UNKNOWN, ConnectorBusinessMessageStatus.CREATED)
                ),
                arguments(
                    "setAsRejected",
                    (Consumer<ConnectorMessageRepository>) repo -> repo.setAsRejected(UNKNOWN)
                ),
                arguments(
                    "setAsConfirmed",
                    (Consumer<ConnectorMessageRepository>) repo -> repo.setAsConfirmed(UNKNOWN)
                ),
                arguments(
                    "setDeliveredToLinkPartnerAt",
                    (Consumer<ConnectorMessageRepository>) repo -> repo.setDeliveredToLinkPartnerAt(
                        UNKNOWN)
                )
            );
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("mutations")
        @WithFullMessageData
        void should_throw_a_not_found_exception(
            String name,
            Consumer<ConnectorMessageRepository> mutation) {
            assertThatThrownBy(() -> mutation.accept(repository))
                .isInstanceOf(ConnectorMessageNotFoundException.class)
                .hasMessageContaining(UNKNOWN);
        }
    }

    @Nested
    @DisplayName("when the database refuses the message")
    class WhenTheDatabaseRefusesTheMessage {
        @Test
        @WithFullMessageData
        void should_throw_when_the_identifier_is_already_used() {
            var duplicate = BusinessMessageTestFixtures.createOutboundMessage()
                                                       .toBuilder().identifier(MESSAGE_ID).build();

            assertThatThrownBy(() -> repository.save(duplicate))
                .isInstanceOf(DataIntegrityViolationException.class);
        }
    }
}
