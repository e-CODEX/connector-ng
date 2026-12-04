/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.evidence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.FileTestFixtures;
import eu.ecodex.connector.config.properties.ConnectorEvidencesPropertiesTestFixtures;
import eu.ecodex.connector.infrastructure.adapter.out.dss.ConnectorDssDocumentSigner;
import eu.ecodex.connector.infrastructure.adapter.out.evidence.builder.ConnectorRemEvidenceBuilder;
import eu.ecodex.connector.infrastructure.adapter.out.evidence.exception.ConnectorEvidenceBuilderException;
import eu.ecodex.connector.infrastructure.adapter.out.evidence.model.ConnectorEvidenceMessageDetails;
import eu.ecodex.connector.infrastructure.adapter.out.evidence.spocseu.model.EDeliveryDetails;
import eu.europa.esig.dss.enumerations.DigestAlgorithm;
import eu.europa.esig.dss.model.DSSDocument;
import eu.europa.esig.dss.model.InMemoryDocument;
import eu.spocseu.edeliverygw.configuration.xsd.EDeliveryDetail;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import javax.xml.XMLConstants;
import javax.xml.namespace.NamespaceContext;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;
import org.etsi.uri._02640.v2.EventReasonType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.w3c.dom.Document;

/**
 * Checks the content of the REM evidences the builder creates, which the mocked signing of
 * {@link ConnectorRemEvidenceBuilderXmlTest} cannot see: the unsigned XML is captured just before
 * it is signed.
 */
@DisplayName("ConnectorRemEvidenceBuilder content")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
class ConnectorRemEvidenceBuilderXmlTest {
    private static final byte[] PREVIOUS_EVIDENCE = FileTestFixtures.readAsBytes(
        "evidence/samples/SUBMISSION_ACCEPTANCE.xml"
    );
    private static final String EVIDENCE_EVENT = "http:uri.etsi.org/02640/Event#";

    private final ConnectorDssDocumentSigner documentSigner = mock(ConnectorDssDocumentSigner.class);

    private byte[] unsignedXml;
    private ConnectorRemEvidenceBuilder builder;

    private static EDeliveryDetails issuerDetails() {
        var server = new EDeliveryDetail.Server();
        server.setGatewayName("Connector Local");
        server.setGatewayAddress("mailto:gateway@connector.example");
        var postalAddress = new EDeliveryDetail.PostalAdress();
        postalAddress.setStreetAddress("Local Street");
        postalAddress.setLocality("Local City");
        postalAddress.setPostalCode("0000");
        postalAddress.setCountry("EU");
        var detail = new EDeliveryDetail();
        detail.setServer(server);
        detail.setPostalAdress(postalAddress);
        return new EDeliveryDetails(detail);
    }

    private static ConnectorEvidenceMessageDetails messageDetails() {
        var details = new ConnectorEvidenceMessageDetails();
        details.setEbmsMessageId("ebms-1");
        details.setNationalMessageId("national-1");
        details.setSenderAddress("alice@sender.eu");
        details.setRecipientAddress("bob@recipient.eu");
        details.setHashValue(new byte[]{1, 2, 3});
        details.setHashAlgorithm("SHA-256");
        return details;
    }

    private static EventReasonType reason() {
        var reason = new EventReasonType();
        reason.setCode("E200");
        reason.setDetails("rejected by the backend");
        return reason;
    }

    private static String xpath(byte[] xml, String expression) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        Document document = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml));
        var evaluator = XPathFactory.newInstance().newXPath();
        evaluator.setNamespaceContext(new NamespaceContext() {
            @Override
            public String getNamespaceURI(String prefix) {
                return switch (prefix) {
                    case "e" -> "http://uri.etsi.org/02640/v2#";
                    case "ds" -> "http://www.w3.org/2000/09/xmldsig#";
                    default -> XMLConstants.NULL_NS_URI;
                };
            }

            @Override
            public String getPrefix(String namespaceUri) {
                return null;
            }

            @Override
            public Iterator<String> getPrefixes(String namespaceUri) {
                return null;
            }
        });
        return (String) evaluator.evaluate(expression, document, XPathConstants.STRING);
    }

    private String xpath(String expression) throws Exception {
        return xpath(unsignedXml, expression);
    }

    private String rootName() throws Exception {
        return xpath("local-name(/*)");
    }

    @BeforeEach
    void createTheBuilder() {
        builder = new ConnectorRemEvidenceBuilder(
            documentSigner, ConnectorEvidencesPropertiesTestFixtures.evidencesProperties()
        ) {
            @Override
            protected byte[] sign(byte[] unsigned) {
                unsignedXml = unsigned;
                return unsigned;
            }
        };
    }

    @Nested
    @DisplayName("submission acceptance rejection")
    class SubmissionAcceptanceRejection {
        @Test
        void should_create_an_acceptance_without_event_reason() throws Exception {
            builder.createSubmissionAcceptanceRejection(
                true,
                null,
                issuerDetails(),
                messageDetails()
            );

            assertThat(rootName()).isEqualTo("SubmissionAcceptanceRejection");
            assertThat(xpath("/e:*/e:EventCode")).isEqualTo(EVIDENCE_EVENT + "Acceptance");
            assertThat(xpath("count(/e:*/e:EventReasons)")).isEqualTo("0");
        }

        @Test
        void should_create_a_rejection_with_its_event_reason() throws Exception {
            builder.createSubmissionAcceptanceRejection(
                false, reason(), issuerDetails(), messageDetails()
            );

            assertThat(xpath("/e:*/e:EventCode")).isEqualTo(EVIDENCE_EVENT + "Rejection");
            assertThat(xpath("/e:*/e:EventReasons/e:EventReason/e:Code")).isEqualTo("E200");
            assertThat(xpath("/e:*/e:EventReasons/e:EventReason/e:Details"))
                .isEqualTo("rejected by the backend");
        }

        @Test
        void should_name_the_issuer_with_its_postal_and_electronic_address() throws Exception {
            builder.createSubmissionAcceptanceRejection(
                true,
                null,
                issuerDetails(),
                messageDetails()
            );

            var issuer = "/e:*/e:EvidenceIssuerDetails";
            assertThat(xpath(issuer + "//e:EntityName/e:Name")).isEqualTo("Connector Local");
            assertThat(xpath(issuer + "//e:StreetAddress")).isEqualTo("Local Street");
            assertThat(xpath(issuer + "//e:Locality")).isEqualTo("Local City");
            assertThat(xpath(issuer + "//e:PostalCode")).isEqualTo("0000");
            assertThat(xpath(issuer + "//e:CountryName")).isEqualTo("EU");
            assertThat(xpath(issuer + "/e:AttributedElectronicAddress"))
                .isEqualTo("mailto:gateway@connector.example");
        }

        @Test
        void should_write_the_sender_as_originator_and_the_recipient_as_destination()
            throws Exception {
            builder.createSubmissionAcceptanceRejection(
                true,
                null,
                issuerDetails(),
                messageDetails()
            );

            assertThat(xpath("/e:*/e:ReplyToAddress")).isEqualTo("alice@sender.eu");
            assertThat(xpath("/e:*/e:SenderDetails/e:AttributedElectronicAddress"))
                .isEqualTo("alice@sender.eu");
            assertThat(xpath(
                "/e:*/e:RecipientsDetails/e:EntityDetails/e:AttributedElectronicAddress"))
                .isEqualTo("bob@recipient.eu");
        }

        @Test
        void should_write_the_message_identifiers_and_the_hash() throws Exception {
            builder.createSubmissionAcceptanceRejection(
                true,
                null,
                issuerDetails(),
                messageDetails()
            );

            var details = "/e:*/e:SenderMessageDetails";
            assertThat(xpath(details + "/e:UAMessageIdentifier")).isEqualTo("national-1");
            assertThat(xpath(details + "/e:MessageIdentifierByREMMD")).isEqualTo("ebms-1");
            assertThat(xpath(details + "/ds:DigestMethod/@Algorithm")).isEqualTo("SHA-256");
            assertThat(xpath(details + "/ds:DigestValue")).isEqualTo("AQID");
        }

        @Test
        void should_write_the_time_of_the_event_and_of_the_submission() throws Exception {
            builder.createSubmissionAcceptanceRejection(
                true,
                null,
                issuerDetails(),
                messageDetails()
            );

            assertThat(xpath("/e:*/e:EventTime")).isNotBlank();
            assertThat(xpath("/e:*/e:SubmissionTime")).isNotBlank();
        }

        @Test
        void should_give_a_new_identifier_to_each_evidence() throws Exception {
            builder.createSubmissionAcceptanceRejection(
                true,
                null,
                issuerDetails(),
                messageDetails()
            );
            var first = xpath("/e:*/e:EvidenceIdentifier");
            builder.createSubmissionAcceptanceRejection(
                true,
                null,
                issuerDetails(),
                messageDetails()
            );
            var second = xpath("/e:*/e:EvidenceIdentifier");

            assertThat(first).isNotBlank().isNotEqualTo(second);
        }

        @Test
        void should_not_sign_the_evidence_itself() throws Exception {
            builder.createSubmissionAcceptanceRejection(
                true,
                null,
                issuerDetails(),
                messageDetails()
            );

            assertThat(xpath("count(//ds:Signature)")).isEqualTo("0");
        }

        @Test
        void should_return_what_the_signature_returns() throws Exception {
            var signed = "signed".getBytes(StandardCharsets.UTF_8);
            var signing = new ConnectorRemEvidenceBuilder(
                documentSigner, ConnectorEvidencesPropertiesTestFixtures.evidencesProperties()
            ) {
                @Override
                protected byte[] sign(byte[] unsigned) {
                    return signed;
                }
            };

            var result = signing.createSubmissionAcceptanceRejection(
                true, null, issuerDetails(), messageDetails()
            );

            assertThat(result).isEqualTo(signed);
        }
    }

    @Nested
    @DisplayName("evidences chained to a previous evidence")
    class ChainedEvidences {
        @ParameterizedTest
        @CsvSource({
            "true, RelayREMMDAcceptanceRejection, Acceptance",
            "false, RelayREMMDAcceptanceRejection, Rejection"
        })
        void should_create_the_relay_remmd_acceptance_or_rejection(
            boolean acceptance, String root, String event) throws Exception {
            builder.createRelayREMMDAcceptanceRejection(
                acceptance, acceptance ? null : reason(), issuerDetails(), PREVIOUS_EVIDENCE
            );

            assertThat(rootName()).isEqualTo(root);
            assertThat(xpath("/e:*/e:EventCode")).isEqualTo(EVIDENCE_EVENT + event);
        }

        @Test
        void should_create_the_relay_remmd_failure() throws Exception {
            builder.createRelayREMMDFailure(reason(), issuerDetails(), PREVIOUS_EVIDENCE);

            assertThat(rootName()).isEqualTo("RelayREMMDFailure");
            assertThat(xpath("/e:*/e:EventCode")).isEqualTo(EVIDENCE_EVENT + "DeliveryExpiration");
            assertThat(xpath("/e:*/e:EventReasons/e:EventReason/e:Code")).isEqualTo("E200");
        }

        @ParameterizedTest
        @CsvSource({
            "true, Delivery",
            "false, NonDelivery"
        })
        void should_create_the_delivery_or_the_non_delivery(boolean delivery, String event)
            throws Exception {
            builder.createDeliveryNonDeliveryToRecipient(
                delivery, delivery ? null : reason(), issuerDetails(), PREVIOUS_EVIDENCE
            );

            assertThat(rootName()).isEqualTo("DeliveryNonDeliveryToRecipient");
            assertThat(xpath("/e:*/e:EventCode")).isEqualTo(EVIDENCE_EVENT + event);
        }

        @ParameterizedTest
        @CsvSource({
            "true, Retrieval",
            "false, RetrievalExpiration"
        })
        void should_create_the_retrieval_or_the_non_retrieval(boolean retrieval, String event)
            throws Exception {
            builder.createRetrievalNonRetrievalByRecipient(
                retrieval, retrieval ? null : reason(), issuerDetails(), PREVIOUS_EVIDENCE
            );

            assertThat(rootName()).isEqualTo("RetrievalNonRetrievalByRecipient");
            assertThat(xpath("/e:*/e:EventCode")).isEqualTo(EVIDENCE_EVENT + event);
        }

        @Test
        void should_write_the_reason_of_a_rejection() throws Exception {
            builder.createRelayREMMDAcceptanceRejection(
                false, reason(), issuerDetails(), PREVIOUS_EVIDENCE
            );

            assertThat(xpath("/e:*/e:EventReasons/e:EventReason/e:Details"))
                .isEqualTo("rejected by the backend");
        }

        @Test
        void should_not_write_a_reason_when_there_is_none() throws Exception {
            builder.createDeliveryNonDeliveryToRecipient(
                true, null, issuerDetails(), PREVIOUS_EVIDENCE
            );

            assertThat(xpath("count(/e:*/e:EventReasons)")).isEqualTo("0");
        }

        @Test
        void should_be_issued_by_the_connector() throws Exception {
            builder.createRelayREMMDAcceptanceRejection(
                true, null, issuerDetails(), PREVIOUS_EVIDENCE
            );

            assertThat(xpath("/e:*/e:EvidenceIssuerDetails//e:EntityName/e:Name"))
                .isEqualTo("Connector Local");
        }

        @Test
        void should_keep_the_message_details_of_the_previous_evidence() throws Exception {
            builder.createDeliveryNonDeliveryToRecipient(
                true, null, issuerDetails(), PREVIOUS_EVIDENCE
            );

            assertThat(xpath("/e:*/e:SenderMessageDetails/e:UAMessageIdentifier"))
                .isEqualTo(xpath(
                    PREVIOUS_EVIDENCE,
                    "/e:*/e:SenderMessageDetails/e:UAMessageIdentifier"
                ))
                .isEqualTo("20171121021011371_domibus-red");
            assertThat(xpath("/e:*/e:SenderMessageDetails/ds:DigestValue"))
                .isEqualTo(xpath(PREVIOUS_EVIDENCE, "/e:*/e:SenderMessageDetails/ds:DigestValue"));
        }

        @Test
        void should_replace_the_signature_of_the_previous_evidence() throws Exception {
            assertThat(xpath(PREVIOUS_EVIDENCE, "count(//ds:Signature)")).isNotEqualTo("0");

            builder.createRelayREMMDAcceptanceRejection(
                true, null, issuerDetails(), PREVIOUS_EVIDENCE
            );

            assertThat(xpath("count(//ds:Signature)")).isEqualTo("0");
        }

        @Test
        void should_give_the_new_evidence_its_own_identifier() throws Exception {
            builder.createRelayREMMDAcceptanceRejection(
                true, null, issuerDetails(), PREVIOUS_EVIDENCE
            );

            assertThat(xpath("/e:*/e:EvidenceIdentifier"))
                .isNotBlank()
                .isNotEqualTo(xpath(PREVIOUS_EVIDENCE, "/e:*/e:EvidenceIdentifier"));
        }

        @Test
        void should_refuse_a_previous_evidence_which_is_not_xml() {
            var notXml = "not an evidence".getBytes(StandardCharsets.UTF_8);

            assertThatThrownBy(() -> builder.createRelayREMMDAcceptanceRejection(
                true, null, issuerDetails(), notXml
            ))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Failed to parse REM evidence document");
        }

        @Test
        void should_refuse_a_missing_previous_evidence() {
            assertThatThrownBy(() -> builder.createRelayREMMDFailure(
                reason(), issuerDetails(), null
            ))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("xmlData must not be null");
        }
    }

    @Nested
    @DisplayName("signing")
    class Signing {
        private final ConnectorRemEvidenceBuilder signingBuilder = new ConnectorRemEvidenceBuilder(
            documentSigner, ConnectorEvidencesPropertiesTestFixtures.evidencesProperties()
        );

        @Test
        void should_sign_the_serialized_evidence_with_the_configured_digest() throws Exception {
            when(documentSigner.signWithXAdES(any(), any(), any(), any()))
                .thenReturn(new InMemoryDocument("signed-evidence".getBytes(StandardCharsets.UTF_8)));

            var result = signingBuilder.createSubmissionAcceptanceRejection(
                true, null, issuerDetails(), messageDetails()
            );

            assertThat(new String(result, StandardCharsets.UTF_8)).isEqualTo("signed-evidence");
            var document = ArgumentCaptor.forClass(DSSDocument.class);
            verify(documentSigner).signWithXAdES(
                document.capture(), any(), eq(DigestAlgorithm.SHA256),
                any()
            );
            assertThat(new String(
                document.getValue().openStream().readAllBytes(),
                StandardCharsets.UTF_8
            ))
                .contains("<SubmissionAcceptanceRejection");
        }

        @Test
        void should_report_a_failure_of_the_signature() {
            var failure = new IllegalStateException("no key");
            when(documentSigner.signWithXAdES(any(), any(), any(), any())).thenThrow(failure);

            assertThatThrownBy(() -> signingBuilder.createSubmissionAcceptanceRejection(
                true, null, issuerDetails(), messageDetails()
            ))
                .isInstanceOf(ConnectorEvidenceBuilderException.class)
                .hasMessage("Signing REM evidence failed")
                .hasCause(failure);
        }
    }
}
