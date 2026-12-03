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

import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentNotFoundException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageNotFoundException;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageBusinessContentRepository;
import eu.ecodex.connector.domain.model.message.content.ConnectorMessageBusinessContent;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.AbstractRepositoryTest;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithContentAndDocumentData;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithMessage;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithMessageAndSecondAttachmentData;
import eu.ecodex.connector.message.ConnectorMessageDocumentTestFixtures;
import eu.ecodex.connector.message.MessageContentTestFixtures;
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
@DisplayName("ConnectorMessageBusinessContentRepository")
public class ConnectorDBMessageBusinessContentRepositoryTest extends AbstractRepositoryTest {
    private static final String MESSAGE_ID =
        "fd2f35e0-1981-4d21-b718-10a802e884b0@connector.ecodex.eu";
    private static final String OTHER_MESSAGE_ID =
        "7b70aa96-dadc-4bca-87d8-5765846bf9ca@connector.ecodex.eu";

    @Autowired
    private ConnectorMessageBusinessContentRepository repository;

    private static Arguments npe(String call, Consumer<ConnectorMessageBusinessContentRepository> consumer) {
        return arguments(call, consumer);
    }

    private int contentsOf(String messageIdentifier) {
        return jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*) FROM connector_message_business_contents c
              JOIN connector_messages m ON c.message_id = m.id
             WHERE m.identifier = ?
            """,
            Integer.class,
            messageIdentifier
        );
    }

    private int documentsOf(String messageIdentifier) {
        return jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*) FROM connector_message_business_documents d
              JOIN connector_message_business_contents c ON d.business_content_id = c.id
              JOIN connector_messages m ON c.message_id = m.id
             WHERE m.identifier = ?
            """,
            Integer.class,
            messageIdentifier
        );
    }

    private int attachmentsOf() {
        return jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*) FROM connector_message_attachments a
              JOIN connector_messages m ON a.message_id = m.id
             WHERE m.identifier = ?
            """,
            Integer.class,
            ConnectorDBMessageBusinessContentRepositoryTest.MESSAGE_ID
        );
    }

    @Nested
    @DisplayName("save")
    class Save {
        private static Stream<ConnectorMessageBusinessContent> createContents() {
            return Stream.of(
                MessageContentTestFixtures.createContent(),
                MessageContentTestFixtures.createContent()
                                          .toBuilder()
                                          .businessDocument(
                                              ConnectorMessageDocumentTestFixtures.createDocumentWithoutSignature())
                                          .build()
            );
        }

        @ParameterizedTest
        @MethodSource("createContents")
        @WithMessageAndSecondAttachmentData
        void should_save_the_business_content(ConnectorMessageBusinessContent businessContent) {
            var savedBusinessContent = repository.save(businessContent, MESSAGE_ID);
            flushAndClear();

            assertThat(savedBusinessContent).isNotNull();
            assertThat(savedBusinessContent.xmlContent()).isNotNull();

            if (savedBusinessContent.businessDocument() != null) {
                assertThat(savedBusinessContent.businessDocument().uuid()).isNotNull();
                assertThat(savedBusinessContent.businessDocument().content()).isNotNull();
                assertThat(savedBusinessContent.businessDocument().aesType()).isEqualTo(
                    businessContent.businessDocument().aesType()
                );

                if (businessContent.businessDocument().detachedSignature() != null) {
                    assertThat(
                        savedBusinessContent.businessDocument().detachedSignature().identifier())
                        .isEqualTo(
                            businessContent.businessDocument().detachedSignature().identifier());
                }
            }
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorMessageBusinessContentRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }

        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe("save(null, MESSAGE_ID)", repo -> repo.save(null, MESSAGE_ID)),
                npe("save(MessageContentTestFixtures.createContent(), null)",
                    repo -> repo.save(MessageContentTestFixtures.createContent(), null)),
                npe("save(null, null)", repo -> repo.save(null, null))
            );
        }
    }

    @Nested
    @DisplayName("delete by message identifier")
    class DeleteByMessageIdentifier {
        @Test
        @WithContentAndDocumentData
        void should_delete_the_business_content_of_the_message() {
            assertThat(contentsOf(MESSAGE_ID)).isEqualTo(1);

            repository.deleteByMessageIdentifier(MESSAGE_ID);
            flushAndClear();

            assertThat(contentsOf(MESSAGE_ID)).isZero();
        }

        @Test
        @WithContentAndDocumentData
        void should_delete_the_business_document_of_the_message() {
            assertThat(documentsOf(MESSAGE_ID)).isPositive();

            repository.deleteByMessageIdentifier(MESSAGE_ID);
            flushAndClear();

            assertThat(documentsOf(MESSAGE_ID)).isZero();
        }

        @Test
        @WithContentAndDocumentData
        void should_not_delete_the_attachments() {
            var attachmentsBefore = attachmentsOf();

            repository.deleteByMessageIdentifier(MESSAGE_ID);
            flushAndClear();

            // attachments are removed later, by the message deletion
            assertThat(attachmentsOf()).isEqualTo(attachmentsBefore);
        }

        @Test
        @WithContentAndDocumentData
        void should_not_delete_the_content_of_other_messages() {
            var otherContentsBefore = contentsOf(OTHER_MESSAGE_ID);
            final var otherDocumentsBefore = documentsOf(OTHER_MESSAGE_ID);

            repository.deleteByMessageIdentifier(MESSAGE_ID);
            flushAndClear();

            assertThat(contentsOf(OTHER_MESSAGE_ID)).isEqualTo(otherContentsBefore);
            assertThat(documentsOf(OTHER_MESSAGE_ID)).isEqualTo(otherDocumentsBefore);
        }

        @Test
        @WithContentAndDocumentData
        void should_be_idempotent_when_called_twice() {
            repository.deleteByMessageIdentifier(MESSAGE_ID);
            flushAndClear();

            assertThatCode(() -> repository.deleteByMessageIdentifier(MESSAGE_ID))
                .doesNotThrowAnyException();
            assertThat(contentsOf(MESSAGE_ID)).isZero();
        }

        @Test
        @WithContentAndDocumentData
        void should_do_nothing_when_the_message_does_not_exist() {
            assertThatCode(() -> repository.deleteByMessageIdentifier("unknown"))
                .doesNotThrowAnyException();
        }

        @Test
        @WithMessage
        void should_do_nothing_when_the_message_has_no_business_content() {
            assertThatCode(() -> repository.deleteByMessageIdentifier(MESSAGE_ID))
                .doesNotThrowAnyException();
        }

        @SuppressWarnings("DataFlowIssue")
        @Test
        void should_throw_when_the_message_identifier_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.deleteByMessageIdentifier(null));
        }
    }

    @Nested
    @DisplayName("assign business document")
    class AssignBusinessDocument {
        @Test
        @WithMessageAndSecondAttachmentData
        void should_assign_the_document_to_the_content() {
            var content = repository.save(
                MessageContentTestFixtures.createContent().toBuilder().businessDocument(null).build(),
                MESSAGE_ID
            );
            flushAndClear();

            var assigned = repository.assignBusinessDocument(
                content.uuid(),
                ConnectorMessageDocumentTestFixtures.createDocumentWithoutSignature()
            );
            flushAndClear();

            assertThat(assigned.businessDocument()).isNotNull();
            assertThat(assigned.businessDocument().uuid()).isNotNull();
            assertThat(assigned.businessDocument().content()).isNotNull();
            assertThat(assigned.uuid()).isEqualTo(content.uuid());
        }

        @Test
        void should_throw_when_an_argument_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.assignBusinessDocument(null, ConnectorMessageDocumentTestFixtures.createDocumentWithoutSignature()));
            assertThatNullPointerException()
                .isThrownBy(() -> repository.assignBusinessDocument("uuid", null));
        }
    }

    @Nested
    @DisplayName("when the referenced row does not exist")
    class WhenTheReferencedRowDoesNotExist {
        @Test
        @WithContentAndDocumentData
        void should_throw_a_not_found_exception_when_the_message_is_unknown() {
            assertThatThrownBy(() -> repository.save(
                MessageContentTestFixtures.createContent(), "unknown-message"))
                .isInstanceOf(ConnectorMessageNotFoundException.class)
                .hasMessageContaining("unknown-message");
        }

        @Test
        @WithMessage
        void should_throw_a_not_found_exception_when_the_xml_attachment_is_unknown() {
            assertThatThrownBy(() -> repository.save(MessageContentTestFixtures.createContent(), MESSAGE_ID))
                .isInstanceOf(ConnectorMessageAttachmentNotFoundException.class);
        }

        @Test
        void should_throw_a_not_found_exception_when_assigning_a_document_to_an_unknown_content() {
            var document = ConnectorMessageDocumentTestFixtures.createDocumentWithoutSignature();

            assertThatThrownBy(() -> repository.assignBusinessDocument("unknown-uuid", document))
                .isInstanceOf(ConnectorMessageNotFoundException.class)
                .hasMessageContaining("unknown-uuid");
        }
    }
}
