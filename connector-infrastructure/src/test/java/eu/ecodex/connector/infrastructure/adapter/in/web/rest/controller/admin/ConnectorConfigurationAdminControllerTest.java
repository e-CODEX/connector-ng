/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.admin;

import static org.assertj.core.api.Assertions.assertThat;

import eu.ecodex.connector.application.port.config.processing.ConnectorMessageProcessingVerificationMode;
import eu.ecodex.connector.domain.model.link.ConnectorLinkMode;
import eu.ecodex.connector.domain.model.message.content.ConnectorBusinessDocumentAESType;
import eu.ecodex.connector.domain.model.security.KeystoreType;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.AbstractWebMvcTest;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.admin.configuration.ConnectorConfigurationAdminController;
import eu.ecodex.connector.infrastructure.config.property.ConnectorMessageProcessingProperties;
import eu.ecodex.connector.infrastructure.config.property.ConnectorQueueProperties;
import eu.ecodex.connector.infrastructure.config.property.businessdocument.AuthenticationValidationProperties;
import eu.ecodex.connector.infrastructure.config.property.businessdocument.ConnectorBusinessDocumentProperties;
import eu.ecodex.connector.infrastructure.config.property.businessdomain.ConnectorBusinessDomainProperties;
import eu.ecodex.connector.infrastructure.config.property.businessdomain.DefaultBusinessDomainPmodeProperties;
import eu.ecodex.connector.infrastructure.config.property.businessdomain.DefaultBusinessDomainProperties;
import eu.ecodex.connector.infrastructure.config.property.common.KeystoreProperties;
import eu.ecodex.connector.infrastructure.config.property.common.PrivateKeyProperties;
import eu.ecodex.connector.infrastructure.config.property.container.ConnectorContainerProperties;
import eu.ecodex.connector.infrastructure.config.property.container.ContainerSignatureProperties;
import eu.ecodex.connector.infrastructure.config.property.evidence.As4IssuerPartyProperties;
import eu.ecodex.connector.infrastructure.config.property.evidence.ConnectorEvidencesProperties;
import eu.ecodex.connector.infrastructure.config.property.evidence.EvidencesIssuerProperties;
import eu.ecodex.connector.infrastructure.config.property.evidence.EvidencesSignatureProperties;
import eu.ecodex.connector.infrastructure.config.property.evidence.PostalAddressProperties;
import eu.ecodex.connector.infrastructure.config.property.link.BackendLinkProperties;
import eu.ecodex.connector.infrastructure.config.property.link.ConnectorLinkProperties;
import eu.ecodex.connector.infrastructure.config.property.link.LinkConfigDetailProperties;
import eu.ecodex.connector.infrastructure.config.property.link.LinkConfigProperties;
import eu.ecodex.connector.infrastructure.config.property.link.LinkEndpointProperties;
import eu.ecodex.connector.infrastructure.config.property.link.LinkPartnerDetailProperties;
import eu.ecodex.connector.infrastructure.config.property.link.LinkPartnerProperties;
import eu.ecodex.connector.infrastructure.config.property.routing.BackendRuleProperties;
import eu.ecodex.connector.infrastructure.config.property.routing.ConnectorMessageRoutingProperties;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import tools.jackson.databind.JsonNode;

@SuppressWarnings("checkstyle:MissingJavadocType")
@DisplayName("ConnectorConfigurationAdminController")
@WebMvcTest(ConnectorConfigurationAdminController.class)
@Import(ConnectorConfigurationAdminControllerTest.ConfigurationBeans.class)
public class ConnectorConfigurationAdminControllerTest extends AbstractWebMvcTest {
    private static final String URL = "/api/v1/admin/configurations";

    private static final String DOMAIN_TRUSTSTORE_PASSWORD = "secret-domain-truststore-password";
    private static final String EVIDENCE_KEYSTORE_PASSWORD = "secret-evidence-keystore-password";
    private static final String EVIDENCE_KEY_PASSWORD = "secret-evidence-key-password";
    private static final String CONTAINER_KEYSTORE_PASSWORD = "secret-container-keystore-password";
    private static final String CONTAINER_KEY_PASSWORD = "secret-container-key-password";
    private static final String LINK_KEYSTORE_PASSWORD = "secret-link-keystore-password";
    private static final String LINK_KEY_PASSWORD = "secret-link-key-password";
    private static final String LINK_TRUSTSTORE_PASSWORD = "secret-link-truststore-password";
    private static final String DOCUMENT_TRUSTSTORE_PASSWORD = "secret-document-truststore-password";

    private JsonNode get(String path) {
        var body = apiClient.get()
                            .uri(URL + path)
                            .exchange()
                            .expectStatus().isOk()
                            .expectHeader().contentType(MediaType.APPLICATION_JSON)
                            .expectBody(JsonNode.class)
                            .returnResult()
                            .getResponseBody();
        assertThat(body).isNotNull();
        return body;
    }

    @Nested
    @DisplayName("GET /business-domains")
    class ListBusinessDomains {
        @Test
        void should_return_the_default_business_domains() {
            var defaults = get("/business-domains").get("defaults");

            assertThat(defaults).hasSize(1);
            assertThat(defaults.get(0).get("identifier").asString())
                .isEqualTo("default_business_domain");
            assertThat(defaults.get(0).get("description").asString()).isEqualTo("description");
            assertThat(defaults.get(0).get("enabled").asBoolean()).isTrue();
            assertThat(defaults.get(0).get("pmode").get("file").asString()).isEqualTo("pmode.xml");
            assertThat(defaults.get(0).get("pmode").get("truststore").asString())
                .isEqualTo("truststore.jks");
        }
    }

    @Nested
    @DisplayName("GET /container")
    class ListContainer {
        @Test
        void should_return_the_signature_of_the_container() {
            var signature = get("/container").get("signature");

            assertThat(signature.get("encryptionAlgorithm").asString()).isEqualTo("RSA");
            assertThat(signature.get("digestAlgorithm").asString()).isEqualTo("SHA256");
            assertThat(signature.get("keystore").get("path").asString())
                .isEqualTo("classpath:keystores/container.jks");
            assertThat(signature.get("keystore").get("type").asString()).isEqualTo("JKS");
            assertThat(signature.get("privateKey").get("alias").asString())
                .isEqualTo("container_key");
        }

        @Test
        void should_return_the_limits_of_the_zip_in_megabytes() {
            var zip = get("/container").get("zip");

            assertThat(zip.get("maxEntries").asInt()).isEqualTo(1000);
            assertThat(zip.get("maxEntrySize").asLong()).isEqualTo(250);
            assertThat(zip.get("maxTotalSize").asLong()).isEqualTo(250);
        }
    }

    @Nested
    @DisplayName("GET /queues")
    class ListQueues {
        @Test
        void should_return_the_name_of_each_queue() {
            var queues = get("/queues");

            assertThat(queues.get("outboundMessageStagingQueue").asString())
                .isEqualTo("outbound-staging");
            assertThat(queues.get("outboundMessageProcessingQueue").asString())
                .isEqualTo("outbound-processing");
            assertThat(queues.get("outboundEvidenceTriggerQueue").asString())
                .isEqualTo("outbound-evidence");
            assertThat(queues.get("inboundMessageStagingQueue").asString())
                .isEqualTo("inbound-staging");
            assertThat(queues.get("inboundMessageProcessingQueue").asString())
                .isEqualTo("inbound-processing");
            assertThat(queues.get("inboundEvidenceTriggerQueue").asString())
                .isEqualTo("inbound-evidence");
            assertThat(queues.get("backendDeliveryQueue").asString()).isEqualTo("backend-delivery");
            assertThat(queues.get("gatewaySubmissionQueue").asString())
                .isEqualTo("gateway-submission");
            assertThat(queues.get("gatewaySubmissionReplyQueue").asString())
                .isEqualTo("gateway-reply");
            assertThat(queues.get("gatewayReceptionQueue").asString())
                .isEqualTo("gateway-reception");
            assertThat(queues.get("resolvedMessageCleanupProcessingQueue").asString())
                .isEqualTo("resolved-cleanup");
        }
    }

    @Nested
    @DisplayName("GET /message-processing")
    class ListMessageProcessing {
        @Test
        void should_return_the_message_processing_configuration() {
            var processing = get("/message-processing");

            assertThat(processing.get("ebmsIdGeneratorEnabled").asBoolean()).isTrue();
            assertThat(processing.get("identifierSuffix").asString()).isEqualTo("id.suffix");
            assertThat(processing.get("ebmsIdSuffix").asString()).isEqualTo("ebms.suffix");
            assertThat(processing.get("transportIdSuffix").asString())
                .isEqualTo("transport.suffix");
            assertThat(processing.get("outboundMessageVerificationMode").asString())
                .isEqualTo("STRICT");
            assertThat(processing.get("inboundMessageVerificationMode").asString())
                .isEqualTo("RELAXED");
            assertThat(processing.get("sendGeneratedEvidencesToBackend").asBoolean()).isFalse();
            assertThat(processing.get("autoTriggerDeliveryEvidences").asBoolean()).isTrue();
        }
    }

    @Nested
    @DisplayName("GET /evidence")
    class ListEvidences {
        @Test
        void should_return_the_signature_of_the_evidences() {
            var signature = get("/evidence").get("signature");

            assertThat(signature.get("digestAlgorithm").asString()).isEqualTo("SHA256");
            assertThat(signature.get("keystore").get("path").asString())
                .isEqualTo("classpath:keystores/evidence.jks");
            assertThat(signature.get("keystore").get("type").asString()).isEqualTo("JKS");
            assertThat(signature.get("privateKey").get("alias").asString())
                .isEqualTo("evidence_key");
        }

        @Test
        void should_return_the_issuer_of_the_evidences() {
            var issuer = get("/evidence").get("issuer");

            assertThat(issuer.get("as4Party").get("name").asString()).isEqualTo("Connector Local");
            assertThat(issuer.get("as4Party").get("endpointAddress").asString())
                .isEqualTo("mailto:gateway@connector.example");
            assertThat(issuer.get("postalAddress").get("street").asString())
                .isEqualTo("Local Street");
            assertThat(issuer.get("postalAddress").get("country").asString()).isEqualTo("EU");
        }
    }

    @Nested
    @DisplayName("GET /business-document")
    class ListBusinessDocument {
        @Test
        void should_return_the_business_document_configuration() {
            var document = get("/business-document");

            assertThat(document.get("country").asString()).isEqualTo("EU");
            assertThat(document.get("serviceProvider").asString()).isEqualTo("provider");
            assertThat(document.get("defaultAdvancedSystemType").asString())
                .isEqualTo("SIGNATURE_BASED");
            assertThat(document.get("authenticationValidation").get("identityProvider")
                               .asString()).isEqualTo("identity-provider");
        }

        @Test
        void should_return_the_validation_of_the_signature() {
            var validation = get("/business-document").get("signature").get("validation");

            assertThat(validation.get("truststore").get("path").asString())
                .isEqualTo("classpath:keystores/document-truststore.jks");
            assertThat(validation.get("truststore").get("type").asString()).isEqualTo("JKS");
            assertThat(validation.get("ocspEnabled").isBoolean()).isTrue();
            assertThat(validation.get("crlEnabled").isBoolean()).isTrue();
        }
    }

    @Nested
    @DisplayName("GET /routing")
    class ListRouting {
        @Test
        void should_return_the_routing_configuration() {
            var routing = get("/routing");

            assertThat(routing.get("enabled").asBoolean()).isTrue();
            assertThat(routing.get("defaultBackendName").asString()).isEqualTo("backend_alice");
        }

        @Test
        void should_return_the_backend_rules() {
            var rules = get("/routing").get("backendRules");

            assertThat(rules).hasSize(1);
            assertThat(rules.get(0).get("linkName").asString()).isEqualTo("backend_bob");
            assertThat(rules.get(0).get("description").asString()).isEqualTo("rule description");
            assertThat(rules.get(0).get("matchClause").asString())
                .isEqualTo("equals(Action, 'a')");
        }
    }

    @Nested
    @DisplayName("GET /backend-link-partners")
    class ListBackendLinkPartners {
        @Test
        void should_return_the_configuration_of_the_link() {
            var backend = get("/backend-link-partners").get("backend").get(0);

            assertThat(backend.get("linkConfig").get("name").asString())
                .isEqualTo("rest-backend");
            var properties = backend.get("linkConfig").get("properties");
            assertThat(properties.get("publishAddress").asString()).isEqualTo("/backend");
            assertThat(properties.get("endpoint").get("encryptAlias").asString())
                .isEqualTo("link_alias");
            assertThat(properties.get("endpoint").get("keystore").get("path").asString())
                .isEqualTo("classpath:keystores/link.jks");
            assertThat(properties.get("endpoint").get("privateKey").get("alias").asString())
                .isEqualTo("link_key");
            assertThat(properties.get("endpoint").get("truststore").get("path").asString())
                .isEqualTo("classpath:keystores/link-truststore.jks");
        }

        @Test
        void should_return_the_link_partners() {
            var partners = get("/backend-link-partners").get("backend").get(0)
                                                         .get("linkPartners");

            assertThat(partners).hasSize(1);
            var partner = partners.get(0);
            assertThat(partner.get("name").asString()).isEqualTo("backend_alice");
            assertThat(partner.get("enabled").asBoolean()).isTrue();
            assertThat(partner.get("senderMode").asString()).isEqualTo("PUSH");
            assertThat(partner.get("submissionMethod").asString()).isEqualTo("SOAP");
            assertThat(partner.get("properties").get("certificateDn").asString())
                .isEqualTo("cn=alice");
            assertThat(partner.get("properties").get("pushAddress").asString())
                .isEqualTo("https://alice.example/push");
        }
    }

    @Nested
    @DisplayName("secrets")
    class Secrets {
        @ParameterizedTest
        @ValueSource(strings = {
            "/business-domains", "/container", "/queues", "/message-processing", "/evidence",
            "/business-document", "/routing", "/backend-link-partners"
        })
        void should_never_return_a_password(String path) {
            var body = apiClient.get()
                                .uri(URL + path)
                                .exchange()
                                .expectStatus().isOk()
                                .expectBody(String.class)
                                .returnResult()
                                .getResponseBody();

            assertThat(body)
                .isNotBlank()
                .doesNotContain(
                    DOMAIN_TRUSTSTORE_PASSWORD,
                    EVIDENCE_KEYSTORE_PASSWORD,
                    EVIDENCE_KEY_PASSWORD,
                    CONTAINER_KEYSTORE_PASSWORD,
                    CONTAINER_KEY_PASSWORD,
                    LINK_KEYSTORE_PASSWORD,
                    LINK_KEY_PASSWORD,
                    LINK_TRUSTSTORE_PASSWORD,
                    DOCUMENT_TRUSTSTORE_PASSWORD
                )
                .doesNotContainIgnoringCase("password");
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ConfigurationBeans {
        private static KeystoreProperties keystore(String path, String password) {
            var keystore = new KeystoreProperties();
            keystore.setPath(path);
            keystore.setPassword(password);
            keystore.setType(KeystoreType.JKS);
            return keystore;
        }

        private static PrivateKeyProperties privateKey(String alias, String password) {
            var privateKey = new PrivateKeyProperties();
            privateKey.setAlias(alias);
            privateKey.setPassword(password);
            return privateKey;
        }

        @Bean
        ConnectorBusinessDomainProperties businessDomainProperties() {
            var pmode = new DefaultBusinessDomainPmodeProperties();
            pmode.setFile("pmode.xml");
            pmode.setTruststore("truststore.jks");
            pmode.setTruststorePassword(DOMAIN_TRUSTSTORE_PASSWORD);
            var domain = new DefaultBusinessDomainProperties();
            domain.setIdentifier("default_business_domain");
            domain.setDescription("description");
            domain.setEnabled(true);
            domain.setPmode(pmode);
            var properties = new ConnectorBusinessDomainProperties();
            properties.setDefaults(List.of(domain));
            return properties;
        }

        @Bean
        ConnectorContainerProperties containerProperties() {
            var signature = new ContainerSignatureProperties();
            signature.setKeystore(
                keystore("classpath:keystores/container.jks", CONTAINER_KEYSTORE_PASSWORD));
            signature.setPrivateKey(privateKey("container_key", CONTAINER_KEY_PASSWORD));
            var properties = new ConnectorContainerProperties();
            properties.setSignature(signature);
            return properties;
        }

        @Bean
        ConnectorQueueProperties queueProperties() {
            return new ConnectorQueueProperties(
                "outbound-staging", "outbound-processing", "outbound-evidence",
                "inbound-staging", "inbound-processing", "inbound-evidence",
                "backend-delivery", "gateway-submission", "gateway-reply", "gateway-reception",
                "resolved-cleanup"
            );
        }

        @Bean
        ConnectorMessageProcessingProperties messageProcessingProperties() {
            return new ConnectorMessageProcessingProperties(
                true, "id.suffix", "ebms.suffix", "transport.suffix",
                ConnectorMessageProcessingVerificationMode.STRICT, ConnectorMessageProcessingVerificationMode.RELAXED,
                false, true
            );
        }

        @Bean
        ConnectorEvidencesProperties evidencesProperties() {
            var signature = new EvidencesSignatureProperties();
            signature.setKeystore(
                keystore("classpath:keystores/evidence.jks", EVIDENCE_KEYSTORE_PASSWORD));
            signature.setPrivateKey(privateKey("evidence_key", EVIDENCE_KEY_PASSWORD));

            var party = new As4IssuerPartyProperties();
            party.setName("Connector Local");
            party.setEndpointAddress("mailto:gateway@connector.example");
            var address = new PostalAddressProperties();
            address.setStreet("Local Street");
            address.setLocality("Local City");
            address.setZipCode("0000");
            address.setCountry("EU");
            var issuer = new EvidencesIssuerProperties();
            issuer.setAs4Party(party);
            issuer.setPostalAddress(address);

            var properties = new ConnectorEvidencesProperties();
            properties.setSignature(signature);
            properties.setIssuer(issuer);
            return properties;
        }

        @Bean
        ConnectorBusinessDocumentProperties businessDocumentProperties() {
            var authentication = new AuthenticationValidationProperties();
            authentication.setIdentityProvider("identity-provider");
            var properties = new ConnectorBusinessDocumentProperties();
            properties.setCountry("EU");
            properties.setServiceProvider("provider");
            properties.setDefaultAdvancedSystemType(
                ConnectorBusinessDocumentAESType.SIGNATURE_BASED);
            properties.setAuthenticationValidation(authentication);
            properties.getSignature().getValidation().setTruststore(
                keystore("classpath:keystores/document-truststore.jks",
                         DOCUMENT_TRUSTSTORE_PASSWORD)
            );
            return properties;
        }

        @Bean
        ConnectorMessageRoutingProperties messageRoutingProperties() {
            var rule = new BackendRuleProperties();
            rule.setLinkName("backend_bob");
            rule.setDescription("rule description");
            rule.setMatchClause("equals(Action, 'a')");
            var properties = new ConnectorMessageRoutingProperties();
            properties.setEnabled(true);
            properties.setDefaultBackendName("backend_alice");
            properties.setBackendRules(List.of(rule));
            return properties;
        }

        @Bean
        ConnectorLinkProperties linkProperties() {
            var endpoint = new LinkEndpointProperties();
            endpoint.setKeystore(keystore("classpath:keystores/link.jks", LINK_KEYSTORE_PASSWORD));
            endpoint.setPrivateKey(privateKey("link_key", LINK_KEY_PASSWORD));
            endpoint.setTruststore(
                keystore("classpath:keystores/link-truststore.jks", LINK_TRUSTSTORE_PASSWORD));
            endpoint.setEncryptAlias("link_alias");
            var configProperties = new LinkConfigDetailProperties();
            configProperties.setEndpoint(endpoint);
            var config = new LinkConfigProperties();
            config.setName("rest-backend");
            config.setProperties(configProperties);

            var partnerDetails = new LinkPartnerDetailProperties();
            partnerDetails.setEncryptionAlias("alice");
            partnerDetails.setCertificateDn("cn=alice");
            partnerDetails.setPushAddress(URI.create("https://alice.example/push"));
            var partner = new LinkPartnerProperties();
            partner.setName("backend_alice");
            partner.setDescription("partner description");
            partner.setEnabled(true);
            partner.setSenderMode(ConnectorLinkMode.PUSH);
            partner.setProperties(partnerDetails);

            var backend = new BackendLinkProperties();
            backend.setLinkConfig(config);
            backend.setLinkPartners(List.of(partner));
            var properties = new ConnectorLinkProperties();
            properties.setBackend(List.of(backend));
            return properties;
        }
    }
}
