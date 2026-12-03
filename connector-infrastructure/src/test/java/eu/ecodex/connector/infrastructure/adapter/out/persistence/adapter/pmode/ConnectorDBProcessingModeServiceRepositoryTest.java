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
import static org.mockito.Mockito.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import eu.ecodex.connector.application.exception.pmode.ConnectorProcessingModeNotFoundException;
import eu.ecodex.connector.application.port.spi.pmode.ConnectorProcessingModeServiceRepository;
import eu.ecodex.connector.businessdomain.BusinessDomainIdentifierTestFixtures;
import eu.ecodex.connector.domain.model.businessdomain.ConnectorBusinessDomainIdentifier;
import eu.ecodex.connector.domain.model.pmode.ConnectorProcessingModeService;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.AbstractRepositoryTest;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithProcessingModeData;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.fixture.WithServiceData;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.pmode.ConnectorProcessingModeEntity;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.repository.pmode.ConnectorProcessingModeServiceJpaRepository;
import eu.ecodex.connector.pmode.ServiceTestFixtures;
import java.util.Comparator;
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
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@DisplayName("ConnectorServiceRepository")
@SuppressWarnings({"checkstyle:MissingJavadocType", "DataFlowIssue", "checkstyle:LineLength"})
public class ConnectorDBProcessingModeServiceRepositoryTest extends AbstractRepositoryTest {
    private static final ConnectorBusinessDomainIdentifier DEFAULT_BUSINESS_DOMAIN =
        BusinessDomainIdentifierTestFixtures.createDefaultBusinessDomainIdentifier();

    @Autowired
    private ConnectorProcessingModeServiceRepository repository;

    private static Arguments npe(String call, Consumer<ConnectorProcessingModeServiceRepository> consumer) {
        return arguments(call, consumer);
    }

    @MockitoSpyBean
    private ConnectorProcessingModeServiceJpaRepository jpaRepository;

    @Nested
    @DisplayName("save all")
    class SaveAll {
        @Test
        @WithProcessingModeData
        void should_save_all_the_services() {
            var service = ServiceTestFixtures.createService();

            var savedServices = repository.saveAll(List.of(service), DEFAULT_BUSINESS_DOMAIN);
            flushAndClear();

            assertThat(savedServices).isNotNull();
            assertThat(savedServices).hasSize(1);

            verify(jpaRepository).saveAll(anyList());
        }

        @Test
        @WithProcessingModeData
        void should_persist_all_the_service_fields() {
            var service = ServiceTestFixtures.createService();

            var savedServices = repository.saveAll(List.of(service), DEFAULT_BUSINESS_DOMAIN);
            flushAndClear();

            assertThat(savedServices)
                .usingRecursiveComparison()
                .isEqualTo(List.of(service));
        }

        @Test
        @WithProcessingModeData
        void should_make_the_saved_service_findable_by_name() {
            var service = ServiceTestFixtures.createService();
            repository.saveAll(List.of(service), DEFAULT_BUSINESS_DOMAIN);
            flushAndClear();

            var found = repository.findByNameAndBusinessDomain(
                service.name(), DEFAULT_BUSINESS_DOMAIN
            );

            assertThat(found).isNotNull();
            assertThat(found.name()).isEqualTo(service.name());
        }

        @Test
        @WithProcessingModeData
        void should_return_an_empty_list_when_there_are_no_services_to_save() {
            var savedServices = repository.saveAll(List.of(), DEFAULT_BUSINESS_DOMAIN);
            flushAndClear();

            assertThat(savedServices).isEmpty();
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorProcessingModeServiceRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }

        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe("saveAll(null, DEFAULT_BUSINESS_DOMAIN)",
                    repo -> repo.saveAll(null, DEFAULT_BUSINESS_DOMAIN)),
                npe("saveAll(List.of(ServiceTestFixtures.createService()), null)",
                    repo -> repo.saveAll(List.of(ServiceTestFixtures.createService()), null)),
                npe("saveAll(null, null)", repo -> repo.saveAll(null, null))
            );
        }
    }

    @Nested
    @DisplayName("find by name and business domain")
    class FindByNameAndBusinessDomain {
        @Test
        @WithServiceData
        void should_find_the_service() {
            var service =
                repository.findByNameAndBusinessDomain("Connector-TEST", DEFAULT_BUSINESS_DOMAIN);

            assertThat(service).isNotNull();
            assertThat(service.name()).isEqualTo("Connector-TEST");
        }

        @Test
        @WithServiceData
        void should_return_null_when_the_service_name_is_unknown() {
            var service =
                repository.findByNameAndBusinessDomain("unknown", DEFAULT_BUSINESS_DOMAIN);

            assertThat(service).isNull();
        }

        @Test
        @WithProcessingModeData
        void should_return_null_when_there_are_no_services() {
            var service =
                repository.findByNameAndBusinessDomain("Connector-TEST", DEFAULT_BUSINESS_DOMAIN);

            assertThat(service).isNull();
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("nullArguments")
        void should_throw_when_an_argument_is_null(
            String name,
            Consumer<ConnectorProcessingModeServiceRepository> call) {
            assertThatNullPointerException().isThrownBy(() -> call.accept(repository));
        }

        static Stream<Arguments> nullArguments() {
            return Stream.of(
                npe("findByNameAndBusinessDomain(null, DEFAULT_BUSINESS_DOMAIN)",
                    repo -> repo.findByNameAndBusinessDomain(null, DEFAULT_BUSINESS_DOMAIN)),
                npe("findByNameAndBusinessDomain(\"Connector-TEST\", null)",
                    repo -> repo.findByNameAndBusinessDomain("Connector-TEST", null)),
                npe("findByNameAndBusinessDomain(null, null)",
                    repo -> repo.findByNameAndBusinessDomain(null, null))
            );
        }
    }

    @Nested
    @DisplayName("find all by business domain identifier")
    class FindAllByBusinessDomainIdentifier {
        @Test
        @WithServiceData
        void should_find_all_the_services() {
            var services = repository.findAllByBusinessDomainIdentifier(DEFAULT_BUSINESS_DOMAIN);

            assertThat(services).isNotNull();
            assertThat(services).hasSize(7);
        }

        @Test
        @WithProcessingModeData
        void should_return_an_empty_list_when_there_are_no_services() {
            var services = repository.findAllByBusinessDomainIdentifier(DEFAULT_BUSINESS_DOMAIN);

            assertThat(services).isEmpty();
        }

        @Test
        @WithServiceData
        void should_return_the_services_sorted_by_name_ascending() {
            var names = repository.findAllByBusinessDomainIdentifier(DEFAULT_BUSINESS_DOMAIN)
                                  .stream()
                                  .map(ConnectorProcessingModeService::name)
                                  .toList();

            assertThat(names).isSortedAccordingTo(Comparator.naturalOrder());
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
            assertThat(ConnectorDBProcessingModeServiceRepository.toDomain(null)).isNull();
        }

        @Test
        void should_map_all_the_fields_of_the_entity() {
            var service = ServiceTestFixtures.createService();
            var entity = ConnectorDBProcessingModeServiceRepository.toEntity(
                service, mock(ConnectorProcessingModeEntity.class)
            );

            var mapped = ConnectorDBProcessingModeServiceRepository.toDomain(entity);

            assertThat(mapped)
                .usingRecursiveComparison()
                .isEqualTo(service);
        }
    }

    @Nested
    @DisplayName("to entity")
    class ToEntity {
        @Test
        void should_map_all_the_fields_and_the_processing_mode() {
            var processingMode = mock(ConnectorProcessingModeEntity.class);
            var service = ServiceTestFixtures.createService();

            var entity = ConnectorDBProcessingModeServiceRepository.toEntity(
                service, processingMode
            );

            assertThat(entity.getName()).isEqualTo(service.name());
            assertThat(entity.getType()).isEqualTo(service.type());
            assertThat(entity.getProcessingMode()).isSameAs(processingMode);
        }
    }

    @Nested
    @DisplayName("when the processing mode does not exist")
    class WhenTheProcessingModeDoesNotExist {
        @Test
        void should_throw_a_not_found_exception_when_saving() {
            var unknown = ConnectorBusinessDomainIdentifier.builder().messageLaneIdentifier("unknown").build();

            assertThatThrownBy(() -> repository.saveAll(List.of(ServiceTestFixtures.createService()), unknown))
                .isInstanceOf(ConnectorProcessingModeNotFoundException.class)
                .hasMessageContaining("unknown");
        }
    }
}
