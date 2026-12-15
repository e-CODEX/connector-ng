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

import eu.ecodex.connector.application.exception.evidence.ConnectorEvidenceNotFoundException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageNotFoundException;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageEvidenceRepository;
import eu.ecodex.connector.domain.model.message.evidence.ConnectorMessageEvidence;
import eu.ecodex.connector.evidence.EvidenceTestFixtures;
import eu.ecodex.connector.fixture.WithMessage;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.AbstractRepositoryTest;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.message.ConnectorMessageEvidenceEntity;
import java.nio.charset.StandardCharsets;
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
@DisplayName("ConnectorMessageEvidenceRepository")
public class ConnectorDBMessageEvidenceRepositoryTest extends AbstractRepositoryTest {
    private static final String MESSAGE_ID =
        "fd2f35e0-1981-4d21-b718-10a802e884b0@connector.ecodex.eu";

    @Autowired
    private ConnectorMessageEvidenceRepository repository;

    private static Arguments npe(String call, Consumer<ConnectorMessageEvidenceRepository> consumer) {
        return arguments(call, consumer);
    }

    @Nested
    @DisplayName("save")
    class Save {
        @Test
        @WithMessage
        void should_save_the_evidence() {
            var evidence = EvidenceTestFixtures.createSubmissionAcceptanceEvidence();

            var saved = repository.save(evidence, MESSAGE_ID);
            flushAndClear();

            assertThat(saved).isNotNull();
            assertThat(saved.uuid()).isNotNull();
            assertThat(saved.createdAt()).isNotNull();
            assertThat(saved.updatedAt()).isNotNull();
        }

        @Test
        @WithMessage
        void should_persist_the_content_and_the_type() {
            var evidence = EvidenceTestFixtures.createSubmissionAcceptanceEvidence();

            var saved = repository.save(evidence, MESSAGE_ID);
            flushAndClear();

            assertThat(saved.content()).isEqualTo(evidence.content());
            assertThat(saved.type()).isEqualTo(evidence.type());
        }

        @Test
        @WithMessage
        void should_not_mark_the_evidence_as_delivered_when_it_is_saved() {
            var evidence = EvidenceTestFixtures.createSubmissionAcceptanceEvidence();

            var saved = repository.save(evidence, MESSAGE_ID);
            flushAndClear();

            assertThat(saved.deliveredToLinkPartnerAt()).isNull();
        }

        @Test
        @WithMessage
        void should_throw_when_the_evidence_content_is_null() {
            var evidenceWithoutContent = ConnectorMessageEvidence
                .builder()
                .type(EvidenceTestFixtures.createSubmissionAcceptanceEvidence().type())
                .content(null)
                .build();

            assertThatThrownBy(() -> repository.save(evidenceWithoutContent, MESSAGE_ID))
                .isInstanceOf(IllegalArgumentException.class);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorMessageEvidenceRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }

        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe("save(…, null)",
                    repo -> repo.save(
                        EvidenceTestFixtures.createSubmissionAcceptanceEvidence(),
                        null
                    )),
                npe("save(null, MESSAGE_ID)", repo -> repo.save(null, MESSAGE_ID)),
                npe("save(null, null)", repo -> repo.save(null, null))
            );
        }
    }

    @Nested
    @DisplayName("find by uuid")
    class FindByUuid {
        @Test
        @WithMessage
        void should_find_the_saved_evidence() {
            var evidence = EvidenceTestFixtures.createSubmissionAcceptanceEvidence();
            var saved = repository.save(evidence, MESSAGE_ID);
            flushAndClear();

            var found = repository.findByUuid(saved.uuid());

            assertThat(found).isNotNull();
            assertThat(found.uuid()).isEqualTo(saved.uuid());
            assertThat(found.content()).isEqualTo(evidence.content());
            assertThat(found.type()).isEqualTo(evidence.type());
        }

        @Test
        void should_return_null_when_the_uuid_is_unknown() {
            var found = repository.findByUuid("unknown-uuid");

            assertThat(found).isNull();
        }

        @Test
        void should_throw_when_the_uuid_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findByUuid(null));
        }
    }

    @Nested
    @DisplayName("find by uuid and backend name")
    class FindByUuidAndBackendName {
        @Test
        @WithMessage
        void should_find_the_evidence_of_the_backend() {
            var saved = repository.save(
                EvidenceTestFixtures.createSubmissionAcceptanceEvidence(), MESSAGE_ID);
            flushAndClear();

            var found = repository.findByUuidAndBackendName(saved.uuid(), "backend_alice");

            assertThat(found).isNotNull();
            assertThat(found.uuid()).isEqualTo(saved.uuid());
        }

        @Test
        @WithMessage
        void should_not_find_the_evidence_of_another_backend() {
            var saved = repository.save(
                EvidenceTestFixtures.createSubmissionAcceptanceEvidence(), MESSAGE_ID);
            flushAndClear();

            var found = repository.findByUuidAndBackendName(saved.uuid(), "backend_bob");

            assertThat(found).isNull();
        }
    }

    @Nested
    @DisplayName("set delivered to link partner at")
    class SetDeliveredToLinkPartnerAt {
        @Test
        @WithMessage
        void should_set_the_delivery_date_of_the_evidence() {
            var saved = repository.save(
                EvidenceTestFixtures.createSubmissionAcceptanceEvidence(),
                MESSAGE_ID
            );
            flushAndClear();
            assertThat(saved.deliveredToLinkPartnerAt()).isNull();

            repository.setDeliveredToLinkPartnerAt(saved.uuid());
            flushAndClear();

            var found = repository.findByUuid(saved.uuid());
            assertThat(found.deliveredToLinkPartnerAt()).isNotNull();
        }

        @Test
        void should_throw_when_the_uuid_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.setDeliveredToLinkPartnerAt(null));
        }
    }

    @Nested
    @DisplayName("to domain")
    class ToDomain {
        @Test
        void should_return_null_when_the_entity_is_null() {
            assertThat(ConnectorDBMessageEvidenceRepository.toDomain(null)).isNull();
        }

        @Test
        void should_map_all_the_fields_of_the_entity() {
            var type = EvidenceTestFixtures.createSubmissionAcceptanceEvidence().type();
            var entity = ConnectorMessageEvidenceEntity
                .builder()
                .content("<evidence/>")
                .type(type)
                .build();

            var evidence = ConnectorDBMessageEvidenceRepository.toDomain(entity);

            assertThat(evidence).isNotNull();
            assertThat(evidence.content())
                .isEqualTo("<evidence/>".getBytes(StandardCharsets.UTF_8));
            assertThat(evidence.type()).isEqualTo(type);
        }
    }

    @Nested
    @DisplayName("when the referenced row does not exist")
    class WhenTheReferencedRowDoesNotExist {
        @Test
        @WithMessage
        void should_throw_a_not_found_exception_when_the_message_is_unknown() {
            assertThatThrownBy(() -> repository.save(
                EvidenceTestFixtures.createSubmissionAcceptanceEvidence(), "unknown-message"))
                .isInstanceOf(ConnectorMessageNotFoundException.class)
                .hasMessageContaining("unknown-message");
        }

        @Test
        void should_throw_a_not_found_exception_when_the_evidence_is_unknown() {
            assertThatThrownBy(() -> repository.setDeliveredToLinkPartnerAt("unknown-uuid"))
                .isInstanceOf(ConnectorEvidenceNotFoundException.class)
                .hasMessageContaining("unknown-uuid");
        }
    }
}
