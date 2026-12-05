/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.security.container;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.exception.container.ConnectorContainerProcessingException;
import eu.ecodex.connector.application.exception.container.ConnectorInvalidContainerException;
import eu.ecodex.connector.application.port.spi.ConnectorFileStorageProvider;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageAttachmentRepository;
import eu.ecodex.connector.application.port.spi.message.ConnectorMessageBusinessContentRepository;
import eu.ecodex.connector.businessdomain.BusinessDomainIdentifierTestFixtures;
import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorAttachmentType;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorMessageAttachment;
import eu.ecodex.connector.domain.model.message.content.ConnectorMessageBusinessContent;
import eu.ecodex.connector.infrastructure.adapter.out.security.AllocationMeter;
import eu.ecodex.connector.infrastructure.adapter.out.security.BaseContainerTest;
import eu.ecodex.connector.infrastructure.adapter.out.security.container.checks.ConnectorContainerDocumentSignatureChecker;
import eu.ecodex.connector.infrastructure.adapter.out.security.container.checks.ConnectorMessageContainerChecker;
import eu.ecodex.connector.infrastructure.adapter.out.security.model.container.ConnectorContainer;
import eu.ecodex.connector.infrastructure.adapter.out.security.model.container.ConnectorContainerBusinessContent;
import eu.ecodex.connector.infrastructure.adapter.out.security.model.token.ConnectorToken;
import eu.ecodex.connector.infrastructure.adapter.out.security.model.token.ConnectorTokenDocument;
import eu.ecodex.connector.infrastructure.adapter.out.security.util.XMLStreamUtil;
import eu.ecodex.connector.infrastructure.config.property.container.ConnectorContainerProperties;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import eu.ecodex.connector.message.MessageAttachmentTestFixtures;
import eu.ecodex.connector.message.MessageContentTestFixtures;
import eu.europa.esig.dss.enumerations.MimeTypeEnum;
import eu.europa.esig.dss.model.InMemoryDocument;
import jakarta.xml.bind.JAXBException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SuppressWarnings("DataFlowIssue")
@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorContainerValidator")
public class ConnectorContainerValidatorTest extends BaseContainerTest {
    private static final String MESSAGE_ID = "cfd0ff14-2b59-499f-b307-f37df0496d8d@connector.ecodex.eu";
    private static final String ASICS_ID = "asics-attachment-id";
    private static final String XML_TOKEN_ID = "xml-token-attachment-id";

    @MockitoBean
    private ConnectorContainerDocumentSignatureChecker signatureChecker;

    @MockitoBean(name = "ConnectorContainerChecker")
    private ConnectorMessageContainerChecker containerChecker;
    @MockitoBean(name = "ConnectorContainerTokenIssuerChecker")
    private ConnectorMessageContainerChecker tokenIssuerChecker;
    @MockitoBean(name = "ConnectorContainerBusinessContentNamesChecker")
    private ConnectorMessageContainerChecker businessContentNamesChecker;
    @MockitoBean(name = "ConnectorContainerBusinessContentDigestChecker")
    private ConnectorMessageContainerChecker businessContentDigestChecker;

    @Mock
    private ConnectorMessageBusinessContentRepository businessContentRepository;
    @Mock
    private ConnectorMessageAttachmentRepository attachmentRepository;
    @Mock
    private ConnectorFileStorageProvider fileStorageProvider;

    private List<ConnectorMessageContainerChecker> checkers;
    private ConnectorContainerValidator validator;

    @BeforeEach
    void setUpValidator() {
        checkers = List.of(
            containerChecker,
            tokenIssuerChecker,
            businessContentNamesChecker,
            businessContentDigestChecker
        );
        validator = new ConnectorContainerValidator(
            checkers,
            signatureChecker,
            businessContentRepository,
            attachmentRepository,
            fileStorageProvider,
            new ConnectorContainerProperties()
        );
    }

    private ConnectorMessageAttachment asicsAttachment() {
        return ConnectorMessageAttachment
            .builder()
            .identifier(ASICS_ID)
            .type(ConnectorAttachmentType.ASICS)
            .build();
    }

    private ConnectorMessageAttachment xmlTokenAttachment() {
        return ConnectorMessageAttachment
            .builder()
            .identifier(XML_TOKEN_ID)
            .type(ConnectorAttachmentType.XML_TOKEN)
            .build();
    }

    private ConnectorMessageBusinessContent businessContent() {
        return ConnectorMessageBusinessContent
            .builder()
            .uuid(UUID.randomUUID().toString())
            .xmlContent(
                ConnectorMessageAttachment
                    .builder()
                    .identifier("xml-content-id")
                    .build()
            )
            .build();
    }

    private ConnectorBusinessMessage messageWith(
        List<ConnectorMessageAttachment> attachments
    ) {
        return BusinessMessageTestFixtures.createInboundMessage()
                                          .toBuilder()
                                          .identifier(MESSAGE_ID)
                                          .businessContent(businessContent())
                                          .attachments(attachments)
                                          .build();
    }

    private ConnectorContainerValidator validatorWithContainer(
        ConnectorContainer container
    ) {
        return new ConnectorContainerValidator(
            checkers,
            signatureChecker,
            businessContentRepository,
            attachmentRepository,
            fileStorageProvider,
            new ConnectorContainerProperties()
        ) {
            @Override
            protected ConnectorContainer buildContainer(
                byte[] asicsBytes,
                byte[] xmlTokenBytes
            ) {
                return container;
            }
        };
    }

    private ConnectorContainer minimalContainer() {
        var pdfBytes = new byte[]{1, 2, 3};

        var pdfDocument = new InMemoryDocument(
            pdfBytes,
            ConnectorContainerFileDefinitions.TOKEN_PDF_REF
        );

        var xmlTokenDocument = new InMemoryDocument(
            "<token/>".getBytes(),
            ConnectorContainerFileDefinitions.TOKEN_XML_REF
        );

        var token = mock(ConnectorToken.class);

        var businessContent = new ConnectorContainerBusinessContent();

        return new ConnectorContainer(
            businessContent,
            token,
            xmlTokenDocument,
            pdfDocument,
            null
        );
    }

    private ConnectorContainer containerWithBusinessDocument() {
        var tokenDoc = mock(ConnectorTokenDocument.class);
        when(tokenDoc.getFilename()).thenReturn("business-document.xml");

        var token = mock(ConnectorToken.class);
        when(token.getDocument()).thenReturn(tokenDoc);

        var businessDssDocument = new InMemoryDocument(
            "<business/>".getBytes(),
            "business-document.xml",
            MimeTypeEnum.XML
        );

        var businessContent = new ConnectorContainerBusinessContent();
        businessContent.setDocument(businessDssDocument);

        var pdfDocument = new InMemoryDocument(
            new byte[]{1, 2, 3},
            ConnectorContainerFileDefinitions.TOKEN_PDF_REF
        );

        var xmlTokenDocument = new InMemoryDocument(
            "<token/>".getBytes(),
            ConnectorContainerFileDefinitions.TOKEN_XML_REF
        );

        return new ConnectorContainer(
            businessContent,
            token,
            xmlTokenDocument,
            pdfDocument,
            null
        );
    }

    private ConnectorContainer containerWithDetachedSignature() {
        var tokenDoc = mock(ConnectorTokenDocument.class);
        when(tokenDoc.getFilename()).thenReturn("business-document.xml");

        var token = mock(ConnectorToken.class);
        when(token.getDocument()).thenReturn(tokenDoc);

        var businessContent = businessContentWithDetachedSignature();

        var pdfDocument = new InMemoryDocument(
            new byte[]{1, 2, 3},
            ConnectorContainerFileDefinitions.TOKEN_PDF_REF
        );

        var xmlTokenDocument = new InMemoryDocument(
            "<token/>".getBytes(),
            ConnectorContainerFileDefinitions.TOKEN_XML_REF
        );

        return new ConnectorContainer(
            businessContent,
            token,
            xmlTokenDocument,
            pdfDocument,
            null
        );
    }

    private ConnectorContainerBusinessContent businessContentWithDetachedSignature() {
        var businessDssDocument = new InMemoryDocument(
            "<business/>".getBytes(),
            "business-document.xml",
            MimeTypeEnum.XML
        );

        var signatureDocument = new InMemoryDocument(
            new byte[]{9, 8, 7},
            "signature.xml",
            MimeTypeEnum.XML
        );

        var businessContent = new ConnectorContainerBusinessContent();
        businessContent.setDocument(businessDssDocument);
        businessContent.setDetachedSignature(signatureDocument);

        return businessContent;
    }

    private void stubContainerAttachments() {
        when(fileStorageProvider.findByIdentifier(ASICS_ID))
            .thenReturn(new byte[]{1});
        when(fileStorageProvider.findByIdentifier(XML_TOKEN_ID))
            .thenReturn(new byte[]{2});
    }

    private void stubAdditionalAttachments() {
        when(attachmentRepository.save(any()))
            .thenReturn(MessageAttachmentTestFixtures.createPDFTrustOKTokenAttachment());
        when(fileStorageProvider.save(any(), any(byte[].class)))
            .thenReturn(UUID.randomUUID().toString());
        doNothing().when(attachmentRepository).attachToMessage(any(), any());
    }

    @Nested
    @DisplayName("message validation")
    class MessageValidation {
        @Test
        void should_reject_null_message() {
            assertThatThrownBy(() -> validator.validate(null))
                .isInstanceOf(NullPointerException.class);

            verifyNoInteractions(fileStorageProvider, attachmentRepository);
        }

        @Test
        void should_reject_message_with_null_attachments() {
            var message = ConnectorBusinessMessage
                .builder()
                .businessDomainIdentifier(
                    BusinessDomainIdentifierTestFixtures
                        .createDefaultBusinessDomainIdentifier()
                )
                .identifier(MESSAGE_ID)
                .businessContent(businessContent())
                .attachments(null)
                .build();

            assertThatThrownBy(() -> validator.validate(message))
                .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(fileStorageProvider);
        }

        @Test
        void should_reject_message_with_no_attachments() {
            assertThatThrownBy(() -> validator.validate(messageWith(List.of())))
                .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(fileStorageProvider);
        }

        @Test
        void should_reject_message_without_asics_attachment() {
            var message = messageWith(List.of(xmlTokenAttachment()));

            assertThatThrownBy(() -> validator.validate(message))
                .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(fileStorageProvider);
        }

        @Test
        void should_reject_message_without_xml_token_attachment() {
            var message = messageWith(List.of(asicsAttachment()));

            assertThatThrownBy(() -> validator.validate(message))
                .isInstanceOf(IllegalArgumentException.class);

            verifyNoInteractions(fileStorageProvider);
        }
    }

    @Nested
    @DisplayName("container processing")
    class ContainerProcessing {
        @Test
        void should_load_asics_and_xml_token_from_storage() {
            validator = validatorWithContainer(minimalContainer());

            stubContainerAttachments();
            when(attachmentRepository.save(any()))
                .thenReturn(MessageAttachmentTestFixtures.createPDFTrustOKTokenAttachment());
            when(fileStorageProvider.save(any(), any(byte[].class)))
                .thenReturn(UUID.randomUUID().toString());
            doNothing().when(attachmentRepository).attachToMessage(any(), any());

            var validatedMessage = validator.validate(
                messageWith(List.of(
                    asicsAttachment(),
                    xmlTokenAttachment()
                ))
            );

            assertThat(validatedMessage).isNotNull();
            assertThat(validatedMessage.attachments())
                .noneMatch(a -> a.type() == ConnectorAttachmentType.ASICS)
                .size().isEqualTo(2);

            verify(fileStorageProvider).findByIdentifier(ASICS_ID);
            verify(fileStorageProvider).findByIdentifier(XML_TOKEN_ID);
        }

        @Test
        void should_persist_pdf_token() {
            validator = validatorWithContainer(minimalContainer());

            stubContainerAttachments();
            stubAdditionalAttachments();

            var validatedMessage = validator.validate(
                messageWith(List.of(
                    asicsAttachment(),
                    xmlTokenAttachment()
                ))
            );

            assertThat(validatedMessage).isNotNull();
            assertThat(validatedMessage.attachments())
                .noneMatch(a -> a.type() == ConnectorAttachmentType.ASICS)
                .size().isEqualTo(2);

            verify(attachmentRepository).save(
                argThat(attachment ->
                            attachment.type()
                                == ConnectorAttachmentType.PDF_TOKEN
                                && "application/pdf".equals(attachment.contentType())
                ));

            verify(attachmentRepository).attachToMessage(
                argThat(id -> id.contains(ConnectorContainerFileDefinitions.PDF_TOKEN_ATTACHMENT_NAME)),
                eq(MESSAGE_ID)
            );
        }

        @Test
        void should_persist_business_document_when_present() {
            validator = validatorWithContainer(
                containerWithBusinessDocument()
            );

            stubContainerAttachments();
            stubAdditionalAttachments();
            when(businessContentRepository.assignBusinessDocument(any(), any()))
                .thenReturn(MessageContentTestFixtures.createContent());

            var validatedMessage = validator.validate(
                messageWith(List.of(
                    asicsAttachment(),
                    xmlTokenAttachment()
                ))
            );

            assertThat(validatedMessage).isNotNull();
            assertThat(validatedMessage.attachments())
                .noneMatch(a -> a.type() == ConnectorAttachmentType.ASICS)
                .size().isEqualTo(2);

            verify(attachmentRepository).save(
                argThat(attachment -> attachment.type() == ConnectorAttachmentType.BUSINESS_DOCUMENT)
            );

            verify(businessContentRepository).assignBusinessDocument(
                any(),
                argThat(document -> document.detachedSignature() == null)
            );
        }

        @Test
        void should_persist_detached_signature_when_present() {
            validator = validatorWithContainer(containerWithDetachedSignature());

            stubContainerAttachments();
            stubAdditionalAttachments();
            when(businessContentRepository.assignBusinessDocument(any(), any()))
                .thenReturn(MessageContentTestFixtures.createContent());

            var validatedMessage = validator.validate(
                messageWith(List.of(asicsAttachment(), xmlTokenAttachment()))
            );

            assertThat(validatedMessage).isNotNull();
            assertThat(validatedMessage.attachments())
                .noneMatch(a -> a.type() == ConnectorAttachmentType.ASICS)
                .size().isEqualTo(2);

            verify(attachmentRepository).save(
                argThat(attachment -> attachment.type() == ConnectorAttachmentType.DETACHED_SIGNATURE
                )
            );

            verify(businessContentRepository).assignBusinessDocument(
                any(),
                argThat(document -> document.detachedSignature() != null)
            );
        }
    }

    @Nested
    @DisplayName("container checks")
    class ContainerChecks {
        private static @NonNull ConnectorContainer getContainer(ConnectorToken token) {
            var tokenXml = new InMemoryDocument(
                "<token/>".getBytes(),
                ConnectorContainerFileDefinitions.TOKEN_XML_REF
            );
            var tokenPdf = new InMemoryDocument(
                new byte[]{1, 2, 3},
                ConnectorContainerFileDefinitions.TOKEN_PDF_REF
            );
            var asicDocument = new InMemoryDocument(
                new byte[]{4, 5, 6},
                ConnectorContainerFileDefinitions.SIGNED_CONTENT_ASIC_REF
            );


            return new ConnectorContainer(
                new ConnectorContainerBusinessContent(),
                token,
                tokenXml,
                tokenPdf,
                asicDocument
            );
        }

        @Test
        void should_run_every_check_against_the_container() {
            var token = mock(ConnectorToken.class);

            var container = getContainer(token);

            validator = validatorWithContainer(container);
            stubContainerAttachments();

            validator.validate(
                messageWith(List.of(
                    asicsAttachment(),
                    xmlTokenAttachment()
                ))
            );

            verify(containerChecker).check(container);
            verify(tokenIssuerChecker).check(container);
            verify(businessContentNamesChecker).check(container);
            verify(businessContentDigestChecker).check(container);
            verify(signatureChecker).check(
                container,
                BusinessDomainIdentifierTestFixtures.createDefaultBusinessDomainIdentifier()
            );
        }

        @Test
        void should_wrap_check_failure_as_container_exception_and_skip_persistence() {
            var container = minimalContainer();
            validator = validatorWithContainer(container);
            stubContainerAttachments();

            doThrow(new IllegalStateException("business content digest mismatch"))
                .when(businessContentDigestChecker).check(any());

            assertThatThrownBy(() ->
                                   validator.validate(
                                       messageWith(List.of(
                                           asicsAttachment(),
                                           xmlTokenAttachment()
                                       ))
                                   )
            )
                .isInstanceOf(ConnectorInvalidContainerException.class)
                .hasCauseInstanceOf(IllegalStateException.class);

            verifyNoInteractions(attachmentRepository, businessContentRepository);
        }
    }

    @Nested
    @DisplayName("container building failures")
    class ContainerBuildingFailures {
        @Test
        void should_wrap_io_exception_as_container_exception() {
            validator = new ConnectorContainerValidator(
                checkers,
                signatureChecker,
                businessContentRepository,
                attachmentRepository,
                fileStorageProvider,
                new ConnectorContainerProperties()
            ) {
                @Override
                protected ConnectorContainer buildContainer(
                    byte[] asicsBytes,
                    byte[] xmlTokenBytes
                ) throws IOException {
                    throw new IOException("simulated I/O failure");
                }
            };

            stubContainerAttachments();

            assertThatThrownBy(
                () ->
                    validator.validate(
                        messageWith(List.of(asicsAttachment(), xmlTokenAttachment()))
                    )
            )
                .isInstanceOf(ConnectorInvalidContainerException.class)
                .hasCauseInstanceOf(IOException.class);
        }

        @Test
        void should_wrap_jaxb_exception_as_container_exception() {
            validator = new ConnectorContainerValidator(
                checkers,
                signatureChecker,
                businessContentRepository,
                attachmentRepository,
                fileStorageProvider,
                new ConnectorContainerProperties()
            ) {
                @Override
                protected ConnectorContainer buildContainer(
                    byte[] asicsBytes,
                    byte[] xmlTokenBytes
                ) throws JAXBException {
                    throw new JAXBException("simulated JAXB failure");
                }
            };

            stubContainerAttachments();

            assertThatThrownBy(() ->
                                   validator.validate(
                                       messageWith(List.of(
                                           asicsAttachment(),
                                           xmlTokenAttachment()
                                       ))
                                   )
            )
                .isInstanceOf(ConnectorInvalidContainerException.class)
                .hasCauseInstanceOf(JAXBException.class);
        }

        @Test
        void should_keep_the_invalid_container_exception_of_the_build() {
            validator = new ConnectorContainerValidator(
                checkers,
                signatureChecker,
                businessContentRepository,
                attachmentRepository,
                fileStorageProvider,
                new ConnectorContainerProperties()
            ) {
                @Override
                protected ConnectorContainer buildContainer(
                    byte[] asicsBytes,
                    byte[] xmlTokenBytes
                ) {
                    throw new ConnectorInvalidContainerException("ASiC-S container is empty");
                }
            };

            stubContainerAttachments();

            assertThatThrownBy(
                () ->
                    validator.validate(
                        messageWith(List.of(asicsAttachment(), xmlTokenAttachment()))
                    )
            )
                .isInstanceOf(ConnectorInvalidContainerException.class)
                .hasMessage("ASiC-S container is empty");
        }
    }

    @Nested
    @DisplayName("container extraction")
    class ContainerExtraction {
        private byte[] zip(String entryName) throws IOException {
            var output = new ByteArrayOutputStream();
            try (var zip = new ZipOutputStream(output)) {
                zip.putNextEntry(new ZipEntry(entryName));
                zip.write(new byte[] {1});
                zip.closeEntry();
            }
            return output.toByteArray();
        }

        private byte[] tokenXml() throws Exception {
            var document = new ConnectorTokenDocument();
            document.setFilename("business.pdf");
            var token = new ConnectorToken();
            token.setDocument(document);

            return XMLStreamUtil.encodeXMLStream(token).toByteArray();
        }

        @Test
        void should_refuse_a_container_without_the_signed_content() throws Exception {
            assertThatThrownBy(() -> validator.buildContainer(zip("other.bin"), tokenXml()))
                .isInstanceOf(ConnectorInvalidContainerException.class)
                .hasMessageContaining("does not contain the signed content");
        }

        @Test
        void should_refuse_a_signed_content_without_the_pdf_trust_token() throws Exception {
            var inner = zip("business.pdf");
            var outer = new ByteArrayOutputStream();
            try (var zip = new ZipOutputStream(outer)) {
                zip.putNextEntry(
                    new ZipEntry(ConnectorContainerFileDefinitions.SIGNED_CONTENT_REF));
                zip.write(inner);
                zip.closeEntry();
            }

            assertThatThrownBy(() -> validator.buildContainer(outer.toByteArray(), tokenXml()))
                .isInstanceOf(ConnectorInvalidContainerException.class)
                .hasMessageContaining("does not contain a PDF trust OK token");
        }

        @Test
        void should_refuse_a_token_which_is_not_xml() {
            assertThatThrownBy(() -> validator.buildContainer(zip("a.bin"), new byte[] {1, 2}))
                .isInstanceOf(ConnectorInvalidContainerException.class)
                .hasMessageContaining("not a valid XML token");
        }
    }

    @Nested
    @DisplayName("stored content failures")
    class StoredContentFailures {
        @Test
        void should_report_a_technical_failure_when_the_stored_content_is_missing() {
            when(fileStorageProvider.findByIdentifier(any())).thenReturn(null);

            assertThatThrownBy(() -> validator.validate(
                messageWith(List.of(asicsAttachment(), xmlTokenAttachment()))
            ))
                .isInstanceOf(ConnectorContainerProcessingException.class)
                .hasMessageContaining("No stored content");
        }

        @Test
        void should_not_reject_the_container_when_the_signature_check_cannot_be_set_up() {
            validator = validatorWithContainer(minimalContainer());
            stubContainerAttachments();
            doThrow(new ConnectorContainerProcessingException("no truststore"))
                .when(signatureChecker).check(any(), any());

            assertThatThrownBy(() -> validator.validate(
                messageWith(List.of(asicsAttachment(), xmlTokenAttachment()))
            ))
                .isInstanceOf(ConnectorContainerProcessingException.class)
                .hasMessage("no truststore");
        }

        @Test
        void should_report_a_technical_failure_when_the_storage_fails() {
            when(fileStorageProvider.findByIdentifier(any()))
                .thenThrow(new IllegalStateException("storage down"));

            assertThatThrownBy(() -> validator.validate(
                messageWith(List.of(asicsAttachment(), xmlTokenAttachment()))
            ))
                .isInstanceOf(ConnectorContainerProcessingException.class)
                .hasCauseInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    @DisplayName("persistence failures")
    class PersistenceFailures {
        private final List<String> uploaded = new ArrayList<>();

        private void givenTheSecondUploadFails() {
            validator = validatorWithContainer(containerWithBusinessDocument());
            stubContainerAttachments();
            when(attachmentRepository.save(any()))
                .thenReturn(MessageAttachmentTestFixtures.createPDFTrustOKTokenAttachment());
            when(fileStorageProvider.save(any(), any(byte[].class)))
                .thenAnswer(invocation -> {
                    ConnectorMessageAttachment attachment = invocation.getArgument(0);
                    uploaded.add(attachment.identifier());
                    if (uploaded.size() == 2) {
                        throw new IllegalStateException("storage down");
                    }
                    return attachment.identifier();
                });
        }

        @Test
        void should_remove_the_uploaded_contents_when_a_later_upload_fails() {
            givenTheSecondUploadFails();

            assertThatThrownBy(() -> validator.validate(
                messageWith(List.of(asicsAttachment(), xmlTokenAttachment()))
            ))
                .isInstanceOf(ConnectorContainerProcessingException.class)
                .hasCauseInstanceOf(IllegalStateException.class);

            assertThat(uploaded).hasSize(2);
            uploaded.forEach(identifier ->
                                 verify(fileStorageProvider).deleteByIdentifier(identifier));
        }

        @Test
        void should_report_the_contents_which_could_not_be_removed() {
            givenTheSecondUploadFails();
            doThrow(new IllegalStateException("cannot delete"))
                .when(fileStorageProvider).deleteByIdentifier(any());

            assertThatThrownBy(() -> validator.validate(
                messageWith(List.of(asicsAttachment(), xmlTokenAttachment()))
            ))
                .isInstanceOf(ConnectorContainerProcessingException.class)
                .hasCauseInstanceOf(IllegalStateException.class)
                .satisfies(e -> assertThat(e.getSuppressed()).hasSize(2));

            // every content is tried, even after a removal failed
            verify(fileStorageProvider, times(2)).deleteByIdentifier(any());
        }

        @Test
        void should_remove_the_contents_when_the_record_cannot_be_saved() {
            validator = validatorWithContainer(containerWithBusinessDocument());
            stubContainerAttachments();
            when(fileStorageProvider.save(any(), any(byte[].class)))
                .thenAnswer(invocation -> {
                    ConnectorMessageAttachment attachment = invocation.getArgument(0);
                    uploaded.add(attachment.identifier());
                    return attachment.identifier();
                });
            when(attachmentRepository.save(any()))
                .thenReturn(MessageAttachmentTestFixtures.createPDFTrustOKTokenAttachment())
                .thenThrow(new IllegalStateException("database down"));

            assertThatThrownBy(() -> validator.validate(
                messageWith(List.of(asicsAttachment(), xmlTokenAttachment()))
            ))
                .isInstanceOf(ConnectorContainerProcessingException.class);

            assertThat(uploaded).hasSize(2);
            uploaded.forEach(identifier ->
                                 verify(fileStorageProvider).deleteByIdentifier(identifier));
        }

        @Test
        void should_keep_the_contents_when_the_container_is_persisted() {
            validator = validatorWithContainer(containerWithBusinessDocument());
            stubContainerAttachments();
            stubAdditionalAttachments();
            when(businessContentRepository.assignBusinessDocument(any(), any()))
                .thenReturn(MessageContentTestFixtures.createContent());

            validator.validate(messageWith(List.of(asicsAttachment(), xmlTokenAttachment())));

            verify(fileStorageProvider, never()).deleteByIdentifier(any());
        }
    }

    @Nested
    @DisplayName("memory")
    class Memory {
        @Test
        void should_not_copy_the_content_it_persists() throws Exception {
            var size = 10_000_000;
            var container = containerWithBusinessDocument();
            container.businessContent().addAttachment(
                new InMemoryDocument(new byte[size], "attachment.bin", MimeTypeEnum.BINARY)
            );
            container.businessContent().setDetachedSignature(
                new InMemoryDocument(new byte[size], "signature.p7b", MimeTypeEnum.BINARY)
            );
            validator = validatorWithContainer(container);
            stubContainerAttachments();
            stubAdditionalAttachments();
            when(businessContentRepository.assignBusinessDocument(any(), any()))
                .thenReturn(MessageContentTestFixtures.createContent());
            var message = messageWith(List.of(asicsAttachment(), xmlTokenAttachment()));

            // the contents are handed to the storage as they are held: a copy would allocate at
            // least the size of the payload
            assertThat(AllocationMeter.allocatedBytes(() -> validator.validate(message)))
                .isLessThan(size);
        }
    }
}
