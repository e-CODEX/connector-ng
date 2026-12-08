/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.soap.controller;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.FileTestFixtures;
import eu.ecodex.connector.SoapMessageSubmitTestFixtures;
import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentException;
import eu.ecodex.connector.application.exception.message.ConnectorLinkPartnerNotOwnerException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageTransportStepNotFoundException;
import eu.ecodex.connector.application.port.api.attachment.ConnectorUploadAttachments;
import eu.ecodex.connector.application.port.api.attachment.FileUploadCommand;
import eu.ecodex.connector.application.port.api.message.outbound.ConnectorOutboundBusinessMessageCommand;
import eu.ecodex.connector.application.port.api.message.outbound.ConnectorOutboundBusinessMessageReceiver;
import eu.ecodex.connector.application.port.api.message.outbound.ConnectorOutboundEvidenceMessageReceiver;
import eu.ecodex.connector.application.port.api.transport.ConnectorAckMessageTransportStep;
import eu.ecodex.connector.application.port.api.transport.ConnectorListPendingTransportStepsIds;
import eu.ecodex.connector.application.port.api.transport.ConnectorRetrieveMessageByTransportId;
import eu.ecodex.connector.application.port.api.transport.ConnectorSetMessagesTransportStepToPull;
import eu.ecodex.connector.application.port.api.transport.command.UpdateMessageTransportCommand;
import eu.ecodex.connector.application.service.message.transport.ConnectorListPendingTransportStepsService;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorMessageAttachment;
import eu.ecodex.connector.domain.model.message.transport.ConnectorMessageTransportStatus;
import eu.ecodex.connector.domain.transition.DomibusConnectorBackendWebService;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageAttachmentType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageResponseType;
import eu.ecodex.connector.domain.transition.DomibusConnectorMessageType;
import eu.ecodex.connector.domain.transition.EmptyRequestType;
import eu.ecodex.connector.domain.transition.GetMessageByIdRequest;
import eu.ecodex.connector.infrastructure.adapter.in.web.ConnectorBackendClientVerifier;
import eu.ecodex.connector.infrastructure.adapter.in.web.soap.helper.ConnectorSOAPMessageAttachmentHelpers;
import eu.ecodex.connector.infrastructure.adapter.in.web.soap.interceptor.ProcessMessageAfterDownload;
import eu.ecodex.connector.infrastructure.adapter.in.web.soap.interceptor.ProcessMessagesAfterDownload;
import eu.ecodex.connector.infrastructure.config.property.filestorage.ConnectorFileStorageProperties;
import eu.ecodex.connector.infrastructure.helper.ConnectorTempFilesHelper;
import eu.ecodex.connector.infrastructure.helper.LegacyMessageHelper;
import eu.ecodex.connector.link.LinkPartnerTestFixtures;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import eu.ecodex.connector.message.MessageAttachmentTestFixtures;
import eu.ecodex.connector.message.TransportStepTestFixtures;
import jakarta.activation.DataHandler;
import jakarta.activation.DataSource;
import jakarta.xml.ws.WebServiceContext;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.UserPrincipal;
import java.util.List;
import org.apache.cxf.interceptor.InterceptorChain;
import org.apache.cxf.jaxws.context.WrappedMessageContext;
import org.apache.cxf.message.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.stubbing.Answer;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorBackendWebServiceController")
public class ConnectorBackendWebServiceControllerTest {
    private static final String TRANSPORT_ID =
        "2921bed4-5587-488b-93a2-c048bc130a12@connector.ecodex.eu_backend_alice";

    @TempDir
    Path uploadDirectory;

    @Mock
    private ConnectorOutboundBusinessMessageReceiver businessMessageReceiver;
    @Mock
    private ConnectorOutboundEvidenceMessageReceiver outboundEvidenceMessageProcessor;
    @Mock
    private ConnectorListPendingTransportStepsIds listPendingMessageIds;
    @Mock
    private ConnectorListPendingTransportStepsService listPendingTransportStepsService;
    @Mock
    private ConnectorRetrieveMessageByTransportId retrieveMessageByTransportId;
    @Mock
    private ConnectorUploadAttachments uploadAttachments;
    @Mock
    private ConnectorBackendClientVerifier backendClientVerifier;
    @Mock
    private ConnectorSetMessagesTransportStepToPull changePendingMessagesStatus;
    @Mock
    private ConnectorAckMessageTransportStep acknowledgeMessageTransportStep;
    @Mock
    private LegacyMessageHelper legacyMessageHelper;
    @Mock
    private WrappedMessageContext wrappedMessageContext;
    @Mock
    private Message cxfMessage;
    @Mock
    private InterceptorChain interceptorChain;
    @Mock
    private WebServiceContext webServiceContext;

    private DomibusConnectorBackendWebService backendWebService;

    @BeforeEach
    void setUp() {
        var attachmentHelpers = new ConnectorSOAPMessageAttachmentHelpers(
            new ConnectorTempFilesHelper(new ConnectorFileStorageProperties(uploadDirectory, null))
        );

        backendWebService = new ConnectorBackendWebServiceController(
            businessMessageReceiver,
            outboundEvidenceMessageProcessor,
            listPendingMessageIds,
            listPendingTransportStepsService,
            retrieveMessageByTransportId,
            uploadAttachments,
            changePendingMessagesStatus,
            acknowledgeMessageTransportStep,
            backendClientVerifier,
            legacyMessageHelper,
            attachmentHelpers
        );
        // @Resource field isn't constructor-injected, so set it manually
        ReflectionTestUtils.setField(backendWebService, "webServiceContext", webServiceContext);
    }

    private List<Path> remainingTempFiles() throws IOException {
        try (var files = Files.list(uploadDirectory)) {
            return files.toList();
        }
    }

    /**
     * Answers an upload with one registered attachment for each file, as the use case does.
     */
    private static Answer<List<ConnectorMessageAttachment>> uploadedAttachments() {
        return invocation -> {
            List<FileUploadCommand> commands = invocation.getArgument(0);

            return commands.stream()
                           .map(command -> MessageAttachmentTestFixtures.createAttachment())
                           .toList();
        };
    }

    private static DataHandler content(byte[] bytes, String declaredType) {
        return new DataHandler(new DataSource() {
            @Override
            public InputStream getInputStream() {
                return new ByteArrayInputStream(bytes);
            }

            @Override
            public OutputStream getOutputStream() {
                throw new UnsupportedOperationException();
            }

            @Override
            public String getContentType() {
                return declaredType;
            }

            @Override
            public String getName() {
                return "content";
            }
        });
    }

    private static DataHandler unreadableContent() {
        return new DataHandler(new DataSource() {
            @Override
            public InputStream getInputStream() throws IOException {
                throw new IOException("content cannot be read");
            }

            @Override
            public OutputStream getOutputStream() {
                throw new UnsupportedOperationException();
            }

            @Override
            public String getContentType() {
                return "application/pdf";
            }

            @Override
            public String getName() {
                return "unreadable";
            }
        });
    }

    private void stubAuthenticatedBackendClient() {
        when(webServiceContext.getUserPrincipal()).thenReturn((UserPrincipal) () -> "CN=alice");
        when(backendClientVerifier.getBackendClient(any()))
            .thenReturn(LinkPartnerTestFixtures.createAliceBackendLinkPartner().name().name());
    }

    private DomibusConnectorMessageResponseType acknowledgeMessage(boolean result) {
        var ackResponse = new DomibusConnectorMessageResponseType();
        ackResponse.setResult(result);
        ackResponse.setAssignedMessageId("12345678-1234-1234-1234-123456789012");
        ackResponse.setResponseForMessageId(
            "3fae4358-7cc9-4929-a17b-4432cbb8b9cc@connector.ecodex.eu");
        ackResponse.setResultMessage("Message acknowledged successfully");
        return ackResponse;
    }

    @Nested
    @DisplayName("submitMessage (backend -> connector)")
    class SubmitMessage {
        @Test
        void should_return_a_successful_ack() {
            stubAuthenticatedBackendClient();
            when(uploadAttachments.execute(any())).thenAnswer(uploadedAttachments());
            when(businessMessageReceiver.execute(any()))
                .thenReturn(BusinessMessageTestFixtures.createOutboundMessage());

            var payload = SoapMessageSubmitTestFixtures.createBackendToConnectorMessage();
            var ack = backendWebService.submitMessage(payload);

            assertThat(ack).isNotNull();
            assertThat(ack.getMessageId())
                .isEqualTo(BusinessMessageTestFixtures.MESSAGE_IDENTIFIER);
            assertThat(ack.getResultMessage()).isNullOrEmpty();
            assertThat(ack.isResult()).isTrue();
        }

        @Test
        void should_return_a_failure_ack_when_an_exception_occurs() {
            stubAuthenticatedBackendClient();
            when(uploadAttachments.execute(any())).thenAnswer(uploadedAttachments());
            when(businessMessageReceiver.execute(any()))
                .thenThrow(new RuntimeException("Error"));

            var payload =
                SoapMessageSubmitTestFixtures.createBackendToConnectorMessageWithoutAttachment();
            var ack = backendWebService.submitMessage(payload);

            assertThat(ack).isNotNull();
            assertThat(ack.getMessageId()).isEqualTo("0093ac10-447c-4946-89a8-dcd9e7a2f4ab");
            assertThat(ack.getResultMessage()).isNotNull();
            assertThat(ack.isResult()).isFalse();
        }
    }

    @Nested
    @DisplayName("submitMessage with an incomplete request")
    class IncompleteSubmission {
        @Test
        void should_return_a_failure_ack_when_the_request_has_no_message_details() {
            stubAuthenticatedBackendClient();
            var payload = SoapMessageSubmitTestFixtures.createBackendToConnectorMessage();
            payload.setMessageDetails(null);

            var ack = backendWebService.submitMessage(payload);

            assertThat(ack.isResult()).isFalse();
            assertThat(ack.getMessageId()).isNull();
            assertThat(ack.getResultMessage()).isNotNull();
        }

        @Test
        void should_tell_the_backend_what_is_missing_and_save_nothing() {
            stubAuthenticatedBackendClient();
            var payload = SoapMessageSubmitTestFixtures.createBackendToConnectorMessage();
            payload.setMessageContent(null);

            var ack = backendWebService.submitMessage(payload);

            assertThat(ack.isResult()).isFalse();
            assertThat(ack.getResultMessage()).isEqualTo("The message has no message content");
            verify(uploadAttachments, never()).execute(any());
            verify(businessMessageReceiver, never()).execute(any());
        }

        @Test
        void should_tell_the_backend_which_file_name_cannot_be_used() {
            stubAuthenticatedBackendClient();
            var payload = SoapMessageSubmitTestFixtures.createBackendToConnectorMessage();
            payload.getMessageAttachments().getFirst().setName("a".repeat(300));

            var ack = backendWebService.submitMessage(payload);

            assertThat(ack.isResult()).isFalse();
            assertThat(ack.getResultMessage()).contains("of the attachment cannot be used");
            verify(uploadAttachments, never()).execute(any());
        }

        @Test
        void should_return_a_failure_ack_when_the_request_is_empty() {
            stubAuthenticatedBackendClient();

            var ack = backendWebService.submitMessage(null);

            assertThat(ack.isResult()).isFalse();
            assertThat(ack.getMessageId()).isNull();
        }
    }

    @Nested
    @DisplayName("listPendingMessageIds")
    class ListPendingMessageIds {
        @Test
        void should_return_the_pending_message_ids() {
            stubAuthenticatedBackendClient();
            when(listPendingMessageIds.execute(any())).thenReturn(List.of(TRANSPORT_ID));

            var response = backendWebService.listPendingMessageIds(new EmptyRequestType());

            assertThat(response).isNotNull();
            assertThat(response.getMessageTransportIds()).containsExactly(TRANSPORT_ID);
        }
    }

    @Nested
    @DisplayName("getMessageById")
    class GetMessageById {
        private static final String LINK_PARTNER = LinkPartnerTestFixtures.ALICE_BACKEND_NAME;

        @Test
        void should_return_the_message() {
            var connectorMessage = BusinessMessageTestFixtures.createInboundMessage();

            stubAuthenticatedBackendClient();
            when(retrieveMessageByTransportId.execute(TRANSPORT_ID, LINK_PARTNER))
                .thenReturn(connectorMessage);
            when(webServiceContext.getMessageContext()).thenReturn(wrappedMessageContext);
            when(wrappedMessageContext.getWrappedMessage()).thenReturn(cxfMessage);
            when(cxfMessage.getInterceptorChain()).thenReturn(interceptorChain);

            var expectedResult = new DomibusConnectorMessageType();
            when(legacyMessageHelper.convertMessage(connectorMessage)).thenReturn(expectedResult);

            var request = new GetMessageByIdRequest();
            request.setMessageTransportId(TRANSPORT_ID);

            var response = backendWebService.getMessageById(request);

            assertThat(response).isNotNull();
            verify(retrieveMessageByTransportId).execute(TRANSPORT_ID, LINK_PARTNER);
            verify(legacyMessageHelper).convertMessage(connectorMessage);

            var interceptorCaptor = ArgumentCaptor.forClass(ProcessMessageAfterDownload.class);
            verify(interceptorChain).add(interceptorCaptor.capture());
            assertThat(interceptorCaptor.getValue()).isInstanceOf(ProcessMessageAfterDownload.class);
        }

        @Test
        void should_fail_when_the_message_is_not_found() {
            var request = new GetMessageByIdRequest();
            request.setMessageTransportId("UNKNOWN-ID");

            stubAuthenticatedBackendClient();
            doThrow(ConnectorMessageTransportStepNotFoundException.class)
                .when(retrieveMessageByTransportId).execute("UNKNOWN-ID", LINK_PARTNER);

            assertThatThrownBy(() -> backendWebService.getMessageById(request))
                .isInstanceOf(ConnectorMessageTransportStepNotFoundException.class);
        }

        @Test
        void should_fail_when_the_backend_link_partner_does_not_own_the_message() {
            var request = new GetMessageByIdRequest();
            request.setMessageTransportId(TRANSPORT_ID);

            stubAuthenticatedBackendClient();

            doThrow(ConnectorLinkPartnerNotOwnerException.class)
                .when(retrieveMessageByTransportId).execute(TRANSPORT_ID, LINK_PARTNER);

            assertThatThrownBy(() -> backendWebService.getMessageById(request))
                .isInstanceOf(ConnectorLinkPartnerNotOwnerException.class);
        }
    }

    @Nested
    @DisplayName("requestMessages (list pending messages)")
    class RequestMessages {
        @Test
        void should_return_the_pending_messages() {
            var transportStep = TransportStepTestFixtures.createTransportStepWithBusinessMessage();

            when(listPendingTransportStepsService.execute(LinkPartnerTestFixtures.ALICE_BACKEND_NAME))
                .thenReturn(List.of(transportStep));
            stubAuthenticatedBackendClient();
            when(webServiceContext.getMessageContext()).thenReturn(wrappedMessageContext);
            when(wrappedMessageContext.getWrappedMessage()).thenReturn(cxfMessage);
            when(cxfMessage.getInterceptorChain()).thenReturn(interceptorChain);

            var expectedResult = new DomibusConnectorMessageType();
            var connectorMessage = transportStep.transportedMessage();
            when(legacyMessageHelper.convertMessage(connectorMessage)).thenReturn(expectedResult);

            var response = backendWebService.requestMessages(new EmptyRequestType());

            assertThat(response).isNotNull();
            verify(listPendingTransportStepsService).execute(LinkPartnerTestFixtures.ALICE_BACKEND_NAME);
            verify(legacyMessageHelper).convertMessage(connectorMessage);

            var interceptorCaptor = ArgumentCaptor.forClass(ProcessMessagesAfterDownload.class);
            verify(interceptorChain).add(interceptorCaptor.capture());
            assertThat(interceptorCaptor.getValue())
                .isInstanceOf(ProcessMessagesAfterDownload.class);
        }

        @Test
        void should_mark_only_the_returned_transport_steps_as_pulled() {
            var transportStep = TransportStepTestFixtures.createTransportStepWithBusinessMessage();

            when(listPendingTransportStepsService.execute(LinkPartnerTestFixtures.ALICE_BACKEND_NAME))
                .thenReturn(List.of(transportStep));
            stubAuthenticatedBackendClient();
            when(webServiceContext.getMessageContext()).thenReturn(wrappedMessageContext);
            when(wrappedMessageContext.getWrappedMessage()).thenReturn(cxfMessage);
            when(cxfMessage.getInterceptorChain()).thenReturn(interceptorChain);
            when(legacyMessageHelper.convertMessage(transportStep.transportedMessage()))
                .thenReturn(new DomibusConnectorMessageType());

            backendWebService.requestMessages(new EmptyRequestType());

            var interceptorCaptor = ArgumentCaptor.forClass(ProcessMessagesAfterDownload.class);
            verify(interceptorChain).add(interceptorCaptor.capture());
            interceptorCaptor.getValue().handleMessage(null);

            verify(changePendingMessagesStatus).execute(
                LinkPartnerTestFixtures.ALICE_BACKEND_NAME,
                List.of(transportStep.identifier())
            );
        }
    }

    @Nested
    @DisplayName("acknowledgeMessage")
    class AcknowledgeMessage {
        @Test
        void should_acknowledge_a_message_with_success() {
            stubAuthenticatedBackendClient();
            doNothing().when(acknowledgeMessageTransportStep).execute(any(), any());

            var response = backendWebService.acknowledgeMessage(acknowledgeMessage(true));

            assertThat(response).isNotNull();
            var command = ArgumentCaptor.forClass(UpdateMessageTransportCommand.class);
            verify(acknowledgeMessageTransportStep).execute(
                eq("3fae4358-7cc9-4929-a17b-4432cbb8b9cc@connector.ecodex.eu"),
                command.capture()
            );
            assertThat(command.getValue().status())
                .isEqualTo(ConnectorMessageTransportStatus.DELIVERED);
            assertThat(command.getValue().remoteMessageIdentifier())
                .isEqualTo("12345678-1234-1234-1234-123456789012");
            assertThat(command.getValue().linkPartnerName()).isEqualTo(LinkPartnerTestFixtures.ALICE_BACKEND_NAME);
            assertThat(command.getValue().errors()).isNull();
        }

        @Test
        void should_acknowledge_a_message_with_failure() {
            stubAuthenticatedBackendClient();
            doNothing().when(acknowledgeMessageTransportStep).execute(any(), any());

            var response = backendWebService.acknowledgeMessage(acknowledgeMessage(false));

            assertThat(response).isNotNull();
            var command = ArgumentCaptor.forClass(UpdateMessageTransportCommand.class);
            verify(acknowledgeMessageTransportStep).execute(any(), command.capture());
            assertThat(command.getValue().status())
                .isEqualTo(ConnectorMessageTransportStatus.FAILED);
        }

        @Test
        void should_failed_when_the_backend_link_partner_does_not_own_the_message() {
            stubAuthenticatedBackendClient();
            doThrow(ConnectorLinkPartnerNotOwnerException.class)
                .when(acknowledgeMessageTransportStep).execute(any(), any());

            assertThatThrownBy(() -> backendWebService.acknowledgeMessage(acknowledgeMessage(true)))
                .isInstanceOf(ConnectorLinkPartnerNotOwnerException.class);
        }
    }

    @Nested
    @DisplayName("uploaded files")
    class UploadedFiles {
        @BeforeEach
        void stubCollaborators() {
            stubAuthenticatedBackendClient();
            when(uploadAttachments.execute(any())).thenAnswer(uploadedAttachments());
            when(businessMessageReceiver.execute(any()))
                .thenReturn(BusinessMessageTestFixtures.createOutboundMessage());
        }

        private FileUploadCommand uploaded(
            DomibusConnectorMessageType payload, String description) {
            backendWebService.submitMessage(payload);

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<FileUploadCommand>> captor = ArgumentCaptor.forClass(List.class);
            verify(uploadAttachments).execute(captor.capture());

            return captor.getValue()
                         .stream()
                         .filter(command -> description.equals(command.description()))
                         .findFirst()
                         .orElseThrow();
        }

        private DomibusConnectorMessageType messageWithDocument(DataHandler document) {
            var payload =
                SoapMessageSubmitTestFixtures.createBackendToConnectorMessageWithoutAttachment();
            payload.getMessageContent().getDocument().setDocument(document);

            return payload;
        }

        @Test
        void should_normalise_the_name_of_an_attachment_like_the_other_names() {
            var payload = SoapMessageSubmitTestFixtures.createBackendToConnectorMessage();
            payload.getMessageAttachments().getFirst().setName("folder\\Annex.pdf");

            var command = uploaded(payload, "Registered attachment");

            assertThat(command.filename()).isEqualTo("folder/Annex.pdf");
        }

        @Test
        void should_detect_the_type_of_the_business_document_from_its_content() {
            var pdf = FileTestFixtures.readAsBytes("raw/test-pdf.pdf");

            var command = uploaded(
                messageWithDocument(content(pdf, "text/plain")), "Registered business document");

            assertThat(command.contentType()).isEqualTo("application/pdf");
        }

        @Test
        void should_use_the_declared_type_when_the_content_does_not_tell() {
            var unknown = new byte[] {1, 2, 3, 4, 5, 6, 7, 8};

            var command = uploaded(
                messageWithDocument(content(unknown, "application/X-Custom; charset=binary")),
                "Registered business document"
            );

            assertThat(command.contentType()).isEqualTo("application/x-custom");
        }

        @Test
        void should_fall_back_to_a_generic_type_when_nothing_tells() {
            var unknown = new byte[] {1, 2, 3, 4, 5, 6, 7, 8};

            var command = uploaded(
                messageWithDocument(content(unknown, "application/octet-stream")),
                "Registered business document"
            );

            assertThat(command.contentType()).isEqualTo("application/octet-stream");
        }
    }

    @Nested
    @DisplayName("business content file name")
    class BusinessContentFileName {
        @Test
        void should_keep_the_name_of_the_source() {
            assertThat(ConnectorBackendWebServiceController.businessContentFileName("form.xml"))
                .isEqualTo("form.xml");
        }

        @Test
        void should_keep_only_the_file_name_of_a_path() {
            assertThat(
                ConnectorBackendWebServiceController.businessContentFileName("dir/sub/form.xml"))
                .isEqualTo("form.xml");
        }

        @Test
        void should_use_a_default_name_when_the_source_has_none() {
            assertThat(ConnectorBackendWebServiceController.businessContentFileName(null))
                .isEqualTo("businessContent.xml");
            assertThat(ConnectorBackendWebServiceController.businessContentFileName(" "))
                .isEqualTo("businessContent.xml");
        }

        @Test
        void should_not_use_the_name_of_a_generated_file() {
            assertThat(
                ConnectorBackendWebServiceController.businessContentFileName("/tmp/default.tmp"))
                .isEqualTo("businessContent.xml");
        }

        @Test
        void should_not_use_a_name_which_cannot_be_used() {
            assertThat(ConnectorBackendWebServiceController.businessContentFileName(
                "a".repeat(300) + ".xml")).isEqualTo("businessContent.xml");
            assertThat(ConnectorBackendWebServiceController.businessContentFileName("dir/"))
                .isEqualTo("businessContent.xml");
        }
    }

    @Nested
    @DisplayName("temp files")
    class TempFiles {
        @BeforeEach
        void stubCollaborators() {
            // lenient: the rejection test overrides businessMessageReceiver, and strict
            // stubs would report the original stubbing as unused
            lenient().when(webServiceContext.getUserPrincipal())
                     .thenReturn((UserPrincipal) () -> "CN=alice");
            lenient().when(backendClientVerifier.getBackendClient(any()))
                     .thenReturn(LinkPartnerTestFixtures.createAliceBackendLinkPartner()
                                                        .name()
                                                        .name());
            lenient().when(uploadAttachments.execute(any())).thenAnswer(uploadedAttachments());
            lenient().when(businessMessageReceiver.execute(any()))
                     .thenReturn(BusinessMessageTestFixtures.createOutboundMessage());
        }

        @Test
        void should_delete_all_temp_files_after_a_successful_submission() throws IOException {
            backendWebService.submitMessage(
                SoapMessageSubmitTestFixtures.createBackendToConnectorMessage());

            assertThat(remainingTempFiles()).isEmpty();
        }

        @Test
        void should_delete_all_temp_files_when_the_connector_rejects_the_message()
            throws IOException {
            when(businessMessageReceiver.execute(any())).thenThrow(new RuntimeException("Error"));

            backendWebService.submitMessage(
                SoapMessageSubmitTestFixtures.createBackendToConnectorMessage());

            assertThat(remainingTempFiles()).isEmpty();
        }

        @Test
        void should_delete_the_temp_files_of_the_attachments_read_before_one_fails()
            throws IOException {
            var unreadable = new DomibusConnectorMessageAttachmentType();
            unreadable.setName("Broken.pdf");
            unreadable.setMimeType("application/pdf");
            unreadable.setAttachment(unreadableContent());
            var payload = SoapMessageSubmitTestFixtures.createBackendToConnectorMessage();
            payload.getMessageAttachments().add(unreadable);

            var ack = backendWebService.submitMessage(payload);

            assertThat(ack.isResult()).isFalse();
            assertThat(remainingTempFiles()).isEmpty();
        }

        @Test
        void should_upload_all_the_files_of_the_message_in_one_call() {
            backendWebService.submitMessage(
                SoapMessageSubmitTestFixtures.createBackendToConnectorMessage());

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<FileUploadCommand>> captor = ArgumentCaptor.forClass(List.class);
            verify(uploadAttachments, times(1)).execute(captor.capture());

            // the attachment, the business document, its detached signature and the XML content
            assertThat(captor.getValue()).hasSize(4);
        }

        @Test
        void should_not_create_the_message_and_delete_the_temp_files_when_the_upload_fails()
            throws IOException {
            doThrow(new ConnectorMessageAttachmentException("storage down"))
                .when(uploadAttachments).execute(any());

            var ack = backendWebService.submitMessage(
                SoapMessageSubmitTestFixtures.createBackendToConnectorMessage());

            assertThat(ack.isResult()).isFalse();
            assertThat(remainingTempFiles()).isEmpty();
            verify(businessMessageReceiver, never()).execute(any());
        }

        @Test
        void should_submit_a_message_which_has_only_xml_content() throws IOException {
            var payload =
                SoapMessageSubmitTestFixtures.createBackendToConnectorMessageWithoutAttachment();
            payload.getMessageContent().setDocument(null);

            var ack = backendWebService.submitMessage(payload);

            assertThat(ack.isResult()).isTrue();

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<FileUploadCommand>> uploads = ArgumentCaptor.forClass(List.class);
            verify(uploadAttachments).execute(uploads.capture());
            // only the XML content is uploaded
            assertThat(uploads.getValue()).hasSize(1);

            var command = ArgumentCaptor.forClass(ConnectorOutboundBusinessMessageCommand.class);
            verify(businessMessageReceiver).execute(command.capture());
            assertThat(command.getValue().businessContent().businessDocument()).isNull();
            assertThat(command.getValue().businessContent().xmlContent()).isNotNull();
            assertThat(remainingTempFiles()).isEmpty();
        }

        @Test
        void should_report_a_failure_when_the_business_document_cannot_be_read()
            throws IOException {
            var payload = SoapMessageSubmitTestFixtures.createBackendToConnectorMessageWithoutAttachment();
            payload.getMessageContent().getDocument().setDocument(unreadableContent());

            var ack = backendWebService.submitMessage(payload);

            assertThat(ack.isResult()).isFalse();
            assertThat(remainingTempFiles()).isEmpty();
            verify(businessMessageReceiver, never()).execute(any());
        }

        @Test
        void should_not_expose_generated_temp_file_names_as_attachment_filenames() {
            backendWebService.submitMessage(
                SoapMessageSubmitTestFixtures.createBackendToConnectorMessage());

            @SuppressWarnings("unchecked")
            ArgumentCaptor<List<FileUploadCommand>> captor = ArgumentCaptor.forClass(List.class);
            verify(uploadAttachments, atLeastOnce()).execute(captor.capture());

            assertThat(captor.getAllValues().stream().flatMap(List::stream))
                .extracting(command -> (String) ReflectionTestUtils.getField(command, "filename"))
                .isNotEmpty()
                .noneMatch(name -> name.startsWith("ws-payload-")
                    || name.startsWith("ws-attachment-"));
        }
    }
}
