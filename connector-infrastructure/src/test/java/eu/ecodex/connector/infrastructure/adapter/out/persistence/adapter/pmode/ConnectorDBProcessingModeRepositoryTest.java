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

import eu.ecodex.connector.application.exception.businessdomain.ConnectorBusinessDomainNotFoundException;
import eu.ecodex.connector.application.exception.pmode.ConnectorProcessingModeNotFoundException;
import eu.ecodex.connector.application.port.spi.pmode.ConnectorProcessingModeRepository;
import eu.ecodex.connector.businessdomain.BusinessDomainIdentifierTestFixtures;
import eu.ecodex.connector.domain.model.businessdomain.ConnectorBusinessDomain;
import eu.ecodex.connector.domain.model.businessdomain.ConnectorBusinessDomainIdentifier;
import eu.ecodex.connector.domain.model.security.ConnectorTruststore;
import eu.ecodex.connector.domain.model.security.KeystoreType;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.AbstractRepositoryTest;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithBusinessDomain;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithPartyAndActionData;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithProcessingModeData;
import eu.ecodex.connector.pmode.ProcessingModeTestFixtures;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

@DisplayName("ConnectorProcessingModeRepository")
@SuppressWarnings({"checkstyle:MissingJavadocType", "checkstyle:LineLength", "DataFlowIssue"})
public class ConnectorDBProcessingModeRepositoryTest extends AbstractRepositoryTest {
    private static final String PROCESSING_MODE_UUID = "4f10aed9-2e5f-4780-87f7-5fe1070d5ccf";
    private static final ConnectorBusinessDomainIdentifier DEFAULT_BUSINESS_DOMAIN =
        BusinessDomainIdentifierTestFixtures.createDefaultBusinessDomainIdentifier();

    @Autowired
    private ConnectorProcessingModeRepository repository;

    private static Arguments npe(String call, Consumer<ConnectorProcessingModeRepository> consumer) {
        return arguments(call, consumer);
    }

    /**
     * Builds a truststore. Adjust here if the {@link ConnectorTruststore} field types differ.
     */
    private static ConnectorTruststore createTruststore(String filename, String password) {
        return ConnectorTruststore
            .builder()
            .content(new byte[] {1, 2, 3})
            .password(password)
            .type(KeystoreType.JKS)
            .filename(filename)
            .build();
    }

    @Nested
    @DisplayName("save a processing mode")
    class Save {
        @Test
        @WithBusinessDomain
        void should_save_the_processing_mode() {
            var processingMode = ProcessingModeTestFixtures.createWithBusinessDomain();

            var savedProcessingMode = repository.save(
                processingMode, processingMode.businessDomain().identifier()
            );
            flushAndClear();

            assertThat(savedProcessingMode).isNotNull();
        }

        @Test
        @WithBusinessDomain
        void should_persist_the_processing_mode_fields() {
            var processingMode = ProcessingModeTestFixtures.createWithBusinessDomain();

            var savedProcessingMode = repository.save(
                processingMode, processingMode.businessDomain().identifier()
            );
            flushAndClear();

            assertThat(savedProcessingMode.description()).isEqualTo(processingMode.description());
            assertThat(savedProcessingMode.content()).isEqualTo(processingMode.content());
            assertThat(savedProcessingMode.filename()).isEqualTo(processingMode.filename());
        }

        @Test
        @WithBusinessDomain
        void should_persist_the_truststore() {
            var processingMode = ProcessingModeTestFixtures.createWithBusinessDomain();

            var savedProcessingMode = repository.save(
                processingMode, processingMode.businessDomain().identifier()
            );
            flushAndClear();

            assertThat(savedProcessingMode.truststore())
                .usingRecursiveComparison()
                .isEqualTo(processingMode.truststore());
        }

        @Test
        @WithBusinessDomain
        void should_make_the_processing_mode_available_through_find_all() {
            var processingMode = ProcessingModeTestFixtures.createWithBusinessDomain();

            repository.save(processingMode, processingMode.businessDomain().identifier());
            flushAndClear();

            assertThat(repository.findAll()).hasSize(1);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorProcessingModeRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }

        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe("save(null, DEFAULT_BUSINESS_DOMAIN)",
                    repo -> repo.save(null, DEFAULT_BUSINESS_DOMAIN)),
                npe("save(ProcessingModeTestFixtures.createWithBusinessDomain(), null)",
                    repo -> repo.save(ProcessingModeTestFixtures.createWithBusinessDomain(), null)),
                npe("save(null, null)", repo -> repo.save(null, null))
            );
        }
    }

    @Nested
    @DisplayName("update the truststore")
    class UpdateTruststore {
        @Test
        @WithProcessingModeData
        void should_create_the_truststore_when_the_processing_mode_has_none() {
            var truststore = createTruststore("truststore.jks", "secret");

            var updated = repository.updateTruststore(PROCESSING_MODE_UUID, truststore);
            flushAndClear();

            assertThat(updated).isNotNull();
            assertThat(updated.truststore())
                .usingRecursiveComparison()
                .isEqualTo(truststore);
        }

        @Test
        @WithProcessingModeData
        void should_replace_the_truststore_when_the_processing_mode_already_has_one() {
            var initial = createTruststore("initial.jks", "initial-secret");
            var replacement = createTruststore("replacement.jks", "replacement-secret");
            repository.updateTruststore(PROCESSING_MODE_UUID, initial);
            flushAndClear();

            var updated = repository.updateTruststore(PROCESSING_MODE_UUID, replacement);
            flushAndClear();

            assertThat(updated.truststore())
                .usingRecursiveComparison()
                .isEqualTo(replacement);
        }

        @Test
        @WithProcessingModeData
        void should_keep_the_processing_mode_data_when_the_truststore_is_updated() {
            var updated = repository.updateTruststore(
                PROCESSING_MODE_UUID,
                createTruststore("truststore.jks", "secret")
            );
            flushAndClear();

            assertThat(updated.uuid()).isEqualTo(PROCESSING_MODE_UUID);
            assertThat(updated.description()).isEqualTo("test processing mode");
            assertThat(updated.filename()).isEqualTo("pmode.xml");
        }

        @Test
        @WithProcessingModeData
        void should_expose_the_new_truststore_when_the_processing_mode_is_found_again() {
            var truststore = createTruststore("truststore.jks", "secret");
            repository.updateTruststore(PROCESSING_MODE_UUID, truststore);
            flushAndClear();

            var found = repository.findByUuid(PROCESSING_MODE_UUID);

            assertThat(found.truststore())
                .usingRecursiveComparison()
                .isEqualTo(truststore);
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorProcessingModeRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }

        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe("updateTruststore(null, createTruststore(\"t.jks\", \"secret\"))",
                    repo -> repo.updateTruststore(null, createTruststore("t.jks", "secret"))),
                npe("updateTruststore(PROCESSING_MODE_UUID, null)",
                    repo -> repo.updateTruststore(PROCESSING_MODE_UUID, null)),
                npe("updateTruststore(null, null)", repo -> repo.updateTruststore(null, null))
            );
        }
    }

    @Nested
    @DisplayName("find by uuid")
    class FindByUuid {
        @Test
        @WithProcessingModeData
        void should_find_the_processing_mode() {
            var processingMode = repository.findByUuid(PROCESSING_MODE_UUID);

            assertThat(processingMode).isNotNull();
            assertThat(processingMode.uuid()).isNotNull();
        }

        @Test
        @WithProcessingModeData
        void should_map_all_the_fields_of_the_processing_mode() {
            var processingMode = repository.findByUuid(PROCESSING_MODE_UUID);

            assertThat(processingMode.uuid()).isEqualTo(PROCESSING_MODE_UUID);
            assertThat(processingMode.description()).isEqualTo("test processing mode");
            assertThat(processingMode.filename()).isEqualTo("pmode.xml");
            assertThat(processingMode.businessDomain().identifier())
                .isEqualTo(DEFAULT_BUSINESS_DOMAIN);
            assertThat(processingMode.createdAt()).isNotNull();
            assertThat(processingMode.updatedAt()).isNotNull();
        }

        @Test
        @WithProcessingModeData
        void should_have_no_truststore_nor_children_when_none_are_seeded() {
            var processingMode = repository.findByUuid(PROCESSING_MODE_UUID);

            assertThat(processingMode.truststore()).isNull();
            assertThat(processingMode.parties()).isEmpty();
            assertThat(processingMode.actions()).isEmpty();
        }

        @Test
        @WithPartyAndActionData
        void should_map_the_parties_and_the_actions() {
            var processingMode = repository.findByUuid(PROCESSING_MODE_UUID);

            assertThat(processingMode.parties()).hasSize(4);
            assertThat(processingMode.actions()).hasSize(31);
        }

        @Test
        void should_return_null_when_the_uuid_is_unknown() {
            var processingMode = repository.findByUuid("unknown-uuid");

            assertThat(processingMode).isNull();
        }

        @Test
        void should_fail_when_the_uuid_is_null() {
            assertThatNullPointerException().isThrownBy(() -> repository.findByUuid(null));
        }
    }

    @Nested
    @DisplayName("find by business domain identifier")
    class FindByBusinessDomainIdentifier {
        @Test
        @WithProcessingModeData
        void should_find_the_processing_mode() {
            var processingMode = repository.findByBusinessDomainIdentifier(DEFAULT_BUSINESS_DOMAIN);

            assertThat(processingMode).isNotNull();
            assertThat(processingMode.businessDomain().identifier())
                .isEqualTo(DEFAULT_BUSINESS_DOMAIN);
        }

        @Test
        @WithProcessingModeData
        void should_find_the_same_processing_mode_as_by_uuid() {
            var byDomain = repository.findByBusinessDomainIdentifier(DEFAULT_BUSINESS_DOMAIN);

            assertThat(byDomain.uuid()).isEqualTo(PROCESSING_MODE_UUID);
        }

        @Test
        @WithProcessingModeData
        void should_return_null_when_the_business_domain_is_unknown() {
            var processingMode = repository.findByBusinessDomainIdentifier(
                ConnectorBusinessDomainIdentifier.builder().build()
            );

            assertThat(processingMode).isNull();
        }

        @Test
        void should_fail_when_the_business_domain_identifier_is_null() {
            assertThatNullPointerException()
                .isThrownBy(() -> repository.findByBusinessDomainIdentifier(null));
        }
    }

    @Nested
    @DisplayName("find all")
    class FindAll {
        @Test
        @WithProcessingModeData
        void should_find_all_the_processing_modes() {
            var processingModes = repository.findAll();

            assertThat(processingModes).isNotNull();
            assertThat(processingModes).hasSize(1);
        }

        @Test
        void should_return_an_empty_list_when_there_are_no_processing_modes() {
            var processingModes = repository.findAll();

            assertThat(processingModes).isEmpty();
        }
    }

    @Nested
    @DisplayName("when the referenced row does not exist")
    class WhenTheReferencedRowDoesNotExist {
        @Test
        void should_throw_a_not_found_exception_when_updating_the_truststore() {
            assertThatThrownBy(() -> repository.updateTruststore(
                "unknown-uuid", createTruststore("t.jks", "secret")))
                .isInstanceOf(ConnectorProcessingModeNotFoundException.class)
                .hasMessageContaining("unknown-uuid");
        }

        @Test
        void should_throw_a_not_found_exception_when_the_business_domain_is_unknown() {
            var processingMode = ProcessingModeTestFixtures.createWithBusinessDomain();
            var unknown = ConnectorBusinessDomain.builder()
                .identifier(ConnectorBusinessDomainIdentifier.builder()
                    .messageLaneIdentifier("unknown").build())
                .build();

            assertThatThrownBy(() -> repository.save(
                processingMode.toBuilder().businessDomain(unknown).build(),
                unknown.identifier()))
                .isInstanceOf(ConnectorBusinessDomainNotFoundException.class)
                .hasMessageContaining("unknown");
        }
    }
}
