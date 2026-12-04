/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.admin.configuration;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.WithUsers;
import eu.ecodex.connector.domain.model.message.content.ConnectorBusinessDocumentAESType;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.configuration.ConnectorBusinessDocumentPropertiesDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.configuration.ConnectorBusinessDomainPropertiesDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.configuration.ConnectorEvidencesPropertiesDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.configuration.ConnectorLinkPropertiesDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.configuration.ConnectorMessageProcessingPropertiesDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.configuration.ConnectorMessageRoutingPropertiesDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.configuration.ConnectorQueuePropertiesDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.configuration.container.ConnectorContainerPropertiesDto;
import eu.ecodex.connector.infrastructure.config.property.businessdocument.ConnectorBusinessDocumentProperties;
import eu.ecodex.connector.infrastructure.config.property.businessdomain.ConnectorBusinessDomainProperties;
import eu.ecodex.connector.infrastructure.config.property.businessdomain.DefaultBusinessDomainProperties;
import eu.ecodex.connector.infrastructure.config.property.common.KeystoreProperties;
import eu.ecodex.connector.infrastructure.config.property.common.PrivateKeyProperties;
import eu.ecodex.connector.infrastructure.config.property.container.ConnectorContainerProperties;
import eu.ecodex.connector.infrastructure.config.property.evidence.ConnectorEvidencesProperties;
import eu.ecodex.connector.infrastructure.config.property.link.ConnectorLinkProperties;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.ParameterizedTypeReference;

public class ConnectorConfigurationAdminControllerTest extends AbstractIntegrationTest {
    private static final String BASE_URL = "/api/v1/admin/configurations";

    @Autowired
    private ConnectorBusinessDomainProperties businessDomainProperties;
    @Autowired
    private ConnectorContainerProperties containerProperties;
    @Autowired
    private ConnectorEvidencesProperties evidencesProperties;
    @Autowired
    private ConnectorBusinessDocumentProperties businessDocumentProperties;
    @Autowired
    private ConnectorLinkProperties linkProperties;

    /**
     * Collects the passwords the connector is configured with, so that the tests can check that
     * the API never sends them.
     */
    private List<String> configuredPasswords() {
        var passwords = new ArrayList<String>();
        businessDomainProperties.getDefaults().stream()
                                .map(DefaultBusinessDomainProperties::getPmode)
                                .filter(Objects::nonNull)
                                .forEach(pmode -> passwords.add(pmode.getTruststorePassword()));
        passwords.add(password(containerProperties.getSignature().getKeystore()));
        passwords.add(passwordOf(containerProperties.getSignature().getPrivateKey()));
        passwords.add(password(evidencesProperties.getSignature().getKeystore()));
        passwords.add(passwordOf(evidencesProperties.getSignature().getPrivateKey()));
        var validation = businessDocumentProperties.getSignature().getValidation();
        passwords.add(password(validation.getTruststore()));
        passwords.add(password(validation.getIgnoreStore()));
        linkProperties.getBackend().forEach(backend -> {
            var endpoint = backend.getLinkConfig().getProperties().getEndpoint();
            passwords.add(password(endpoint.getKeystore()));
            passwords.add(passwordOf(endpoint.getPrivateKey()));
            passwords.add(password(endpoint.getTruststore()));
        });

        return passwords.stream().filter(StringUtils::isNotBlank).distinct().toList();
    }

    private static String password(KeystoreProperties keystore) {
        return keystore == null ? null : keystore.getPassword();
    }

    private static String passwordOf(PrivateKeyProperties privateKey) {
        return privateKey == null ? null : privateKey.getPassword();
    }

    @Test
    @WithUsers
    void should_list_business_domains_configurations_successfully() {
        apiClient.get()
                 .uri(BASE_URL + "/business-domains")
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().isOk()
                 .expectBody(new ParameterizedTypeReference<ConnectorBusinessDomainPropertiesDto>() {
                 })
                 .value(result -> {
                     assert result != null;
                     var defaults = result.defaults();
                     assertThat(defaults).isNotEmpty();
                 });
    }

    @Test
    @WithUsers
    void should_list_container_configurations_successfully() {
        apiClient.get()
                 .uri(BASE_URL + "/container")
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().isOk()
                 .expectBody(new ParameterizedTypeReference<ConnectorContainerPropertiesDto>() {
                 })
                 .value(result -> {
                     assert result != null;
                     var signature = result.signature();
                     assertThat(signature).isNotNull();
                     assertThat(signature.privateKey()).isNotNull();
                     assertThat(signature.keystore()).isNotNull();
                 });
    }

    @Test
    @WithUsers
    void should_list_queues_configuration_successfully() {
        apiClient.get()
                 .uri(BASE_URL + "/queues")
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().isOk()
                 .expectBody(new ParameterizedTypeReference<ConnectorQueuePropertiesDto>() {
                 })
                 .value(result -> {
                     assertThat(result).isNotNull();
                     assert result != null;
                     assertThat(result.outboundEvidenceTriggerQueue()).isNotNull();
                     assertThat(result.inboundMessageStagingQueue())
                         .isEqualTo("connector.queues.inbound-message-staging-queue");
                     assertThat(result.gatewayReceptionQueue())
                         .isEqualTo("domibus.backend.jms.outQueue");
                     assertThat(result.resolvedMessageCleanupProcessingQueue()).isNotBlank();
                 });
    }

    @Test
    @WithUsers
    void should_list_message_processing_configuration_successfully() {
        apiClient.get()
                 .uri(BASE_URL + "/message-processing")
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().isOk()
                 .expectBody(
                     new ParameterizedTypeReference<ConnectorMessageProcessingPropertiesDto>() {
                     })
                 .value(result -> {
                     assertThat(result).isNotNull();
                     assert result != null;
                     assertThat(result.identifierSuffix()).isNotNull();
                     assertThat(result.ebmsIdGeneratorEnabled()).isTrue();
                 });
    }

    @Test
    @WithUsers
    void should_list_evidence_configuration_successfully() {
        apiClient.get()
                 .uri(BASE_URL + "/evidence")
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().isOk()
                 .expectBody(new ParameterizedTypeReference<ConnectorEvidencesPropertiesDto>() {
                 })
                 .value(result -> {
                     assertThat(result).isNotNull();
                     assert result != null;
                     assertThat(result.signature()).isNotNull();
                     assertThat(result.issuer()).isNotNull();
                 });
    }

    @Test
    @WithUsers
    void should_return_the_keystore_and_the_alias_of_the_evidence_signature() {
        var signature = evidencesProperties.getSignature();

        apiClient.get()
                 .uri(BASE_URL + "/evidence")
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().isOk()
                 .expectBody(ConnectorEvidencesPropertiesDto.class)
                 .value(result -> {
                     assertThat(result).isNotNull();
                     assert result != null;
                     assertThat(result.signature().keystore().path())
                         .isEqualTo(signature.getKeystore().getPath());
                     assertThat(result.signature().keystore().type())
                         .isEqualTo(signature.getKeystore().getType());
                     assertThat(result.signature().privateKey().alias())
                         .isEqualTo(signature.getPrivateKey().getAlias());
                 });
    }

    @Test
    @WithUsers
    void should_return_the_files_of_the_default_business_domains() {
        var configured = businessDomainProperties.getDefaults().getFirst();

        apiClient.get()
                 .uri(BASE_URL + "/business-domains")
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().isOk()
                 .expectBody(ConnectorBusinessDomainPropertiesDto.class)
                 .value(result -> {
                     assertThat(result).isNotNull();
                     assert result != null;
                     var first = result.defaults().getFirst();
                     assertThat(first.identifier()).isEqualTo(configured.getIdentifier());
                     assertThat(first.enabled()).isEqualTo(configured.isEnabled());
                     if (configured.getPmode() == null) {
                         assertThat(first.pmode()).isNull();
                     } else {
                         assertThat(first.pmode().file())
                             .isEqualTo(configured.getPmode().getFile());
                         assertThat(first.pmode().truststore())
                             .isEqualTo(configured.getPmode().getTruststore());
                     }
                 });
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/business-domains", "/container", "/queues", "/message-processing", "/evidence",
        "/business-document", "/routing", "/backend-link-partners"
    })
    @WithUsers
    void should_never_return_a_configured_password(String path) {
        var passwords = configuredPasswords();
        assertThat(passwords).isNotEmpty();

        var body = apiClient.get()
                            .uri(BASE_URL + path)
                            .headers(asAdmin())
                            .exchange()
                            .expectStatus().isOk()
                            .expectBody(String.class)
                            .returnResult()
                            .getResponseBody();

        assertThat(body).isNotBlank().doesNotContainIgnoringCase("password");
        passwords.forEach(password -> assertThat(body).doesNotContain(password));
    }

    @Test
    @WithUsers
    void should_list_business_document_configuration_successfully() {
        apiClient.get()
                 .uri(BASE_URL + "/business-document")
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().isOk()
                 .expectBody(new ParameterizedTypeReference<ConnectorBusinessDocumentPropertiesDto>() {
                 })
                 .value(result -> {
                     assert result != null;
                     assertThat(result.getCountry()).isNotNull();
                     assertThat(result.getCountry()).isEqualTo("BL");
                     assertThat(result.getServiceProvider()).isEqualTo("TestProvider");
                     assertThat(result.getSignature()).isNotNull();
                     assertThat(result.getDefaultAdvancedSystemType()).isEqualTo(
                         ConnectorBusinessDocumentAESType.SIGNATURE_BASED);
                     assertThat(result.getAuthenticationValidation()).isNotNull();
                     assertThat(result.getSignature()).isNotNull();
                 });
    }

    @Test
    @WithUsers
    void should_list_message_routing_configuration_successfully() {
        apiClient.get()
                 .uri(BASE_URL + "/routing")
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().isOk()
                 .expectBody(new ParameterizedTypeReference<ConnectorMessageRoutingPropertiesDto>() {
                 })
                 .value(result -> {
                     assertThat(result).isNotNull();
                     assert result != null;
                     assertThat(result.enabled()).isTrue();
                     assertThat(result.defaultBackendName()).isEqualTo("backend_alice");
                     assertThat(result.backendRules()).isNotEmpty();
                 });
    }

    @Test
    @WithUsers
    void should_list_backend_link_partners_configuration_successfully() {
        apiClient.get()
                 .uri(BASE_URL + "/backend-link-partners")
                 .headers(asAdmin())
                 .exchange()
                 .expectStatus().isOk()
                 .expectBody(new ParameterizedTypeReference<ConnectorLinkPropertiesDto>() {
                 })
                 .value(result -> {
                     assertThat(result).isNotNull();
                     assert result != null;
                     assertThat(result.getBackend()).isNotEmpty();
                     assertThat(result.getBackend().getFirst().getLinkConfig()).isNotNull();
                 });
    }
}
