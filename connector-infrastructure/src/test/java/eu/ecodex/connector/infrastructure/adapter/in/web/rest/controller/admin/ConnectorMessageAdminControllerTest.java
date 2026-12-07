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

import static org.assertj.core.api.AssertionsForClassTypes.assertThat;
import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.ecodex.connector.application.exception.c2ctest.ConnectorC2CTestMessageDisabledException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageNotFoundException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageTransportStepNotFoundException;
import eu.ecodex.connector.application.port.api.message.ConnectorListMessages;
import eu.ecodex.connector.application.port.api.message.ConnectorRetrieveMessage;
import eu.ecodex.connector.application.port.api.message.ConnectorRetrieveMessageReport;
import eu.ecodex.connector.application.port.api.message.ConnectorRetrieveMessageStats;
import eu.ecodex.connector.application.port.api.message.c2ctest.ConnectorSendOutboundC2CTestMessage;
import eu.ecodex.connector.application.port.api.message.c2ctest.ConnectorTestBusinessMessageCommand;
import eu.ecodex.connector.application.port.api.transport.ConnectorRetrieveTransportStepByMessageIdentifier;
import eu.ecodex.connector.application.port.query.paging.ConnectorPageResult;
import eu.ecodex.connector.application.port.query.stats.ConnectorMessageStats;
import eu.ecodex.connector.application.port.query.stats.report.ConnectorMessageReportExportFormat;
import eu.ecodex.connector.application.port.query.stats.report.summary.ConnectorMessageReportSummary;
import eu.ecodex.connector.application.port.spi.ConnectorMessageReportExporter;
import eu.ecodex.connector.businessdomain.BusinessDomainIdentifierTestFixtures;
import eu.ecodex.connector.domain.model.businessdomain.ConnectorBusinessDomainIdentifier;
import eu.ecodex.connector.domain.model.message.attachment.ConnectorMessageAttachment;
import eu.ecodex.connector.domain.model.message.content.ConnectorMessageBusinessContent;
import eu.ecodex.connector.domain.model.pmode.ConnectorPartyRoleType;
import eu.ecodex.connector.domain.model.pmode.ConnectorProcessingModeParty;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.AbstractWebMvcTest;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.admin.message.ConnectorMessageAdminController;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.message.ConnectorMessageDetailDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.message.ConnectorMessageDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.dto.transport.ConnectorMessageTransportStepDto;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.parser.ConnectorRestOutboundMessageParser;
import eu.ecodex.connector.infrastructure.adapter.out.export.ConnectorMessageReportExporterFactory;
import eu.ecodex.connector.message.AS4PropertiesTestFixtures;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import eu.ecodex.connector.message.MessageAttachmentTestFixtures;
import eu.ecodex.connector.message.MessageReportTestFixtures;
import eu.ecodex.connector.message.MessageStatsTestFixtures;
import eu.ecodex.connector.message.TransportStepTestFixtures;
import eu.ecodex.connector.pmode.PartyTestFixtures;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorMessageAdminController")
@WebMvcTest(ConnectorMessageAdminController.class)
public class ConnectorMessageAdminControllerTest extends AbstractWebMvcTest {
    private static final String URL = "/api/v1/admin/messages";
    private static final String URL_TEST_MESSAGE = "/api/v1/admin/messages/outbound/test";
    private static final String URL_STATS = "/api/v1/admin/messages/stats";
    private static final String URL_REPORT = "/api/v1/admin/messages/reports";
    private static final String URL_REPORT_EXPORT = "/api/v1/admin/messages/reports/export?format"
        + "=%s";
    private static final String URL_MESSAGE_DETAIL = "/api/v1/admin/messages/%s";
    private static final String URL_TRANSPORT_STEP = "/api/v1/admin/messages/%s/transport-steps";

    private static final String MESSAGE_ID =
        BusinessMessageTestFixtures.MESSAGE_IDENTIFIER;
    private static final String BUSINESS_DOMAIN_IDENTIFIER =
        BusinessDomainIdentifierTestFixtures.DEFAULT_IDENTIFIER;
    private static final String BACKEND_MESSAGE_IDENTIFIER =
        "56ed1a8f-b089-4615-9ddd-da302a665a11@backend_system";
    private static final String CONVERSATION_IDENTIFIER = AS4PropertiesTestFixtures.CONVERSATION_IDENTIFIER;
    private static final String PARTY_IDENTIFIER_TYPE =
        PartyTestFixtures.PARTY_ID_TYPE;

    @MockitoBean
    private ConnectorListMessages listMessages;
    @MockitoBean
    private ConnectorRetrieveMessage retrieveMessage;
    @MockitoBean
    private ConnectorRetrieveTransportStepByMessageIdentifier retrieveTransportStep;
    @MockitoBean
    private ConnectorRetrieveMessageStats retrieveMessageStats;
    @MockitoBean
    private ConnectorRetrieveMessageReport retrieveMessageReport;
    @MockitoBean
    private ConnectorMessageReportExporterFactory reportExporterFactory;
    @MockitoBean
    private ConnectorSendOutboundC2CTestMessage sendTestMessage;
    @MockitoBean
    private ConnectorRestOutboundMessageParser restOutboundMessageParser;
    @Mock
    private ConnectorMessageReportExporter csvExporter;
    @Mock
    private ConnectorMessageReportExporter jsonExporter;
    @Mock
    private ConnectorMessageReportExporter xlsxExporter;

    private ConnectorMessageReportExporter exporterFor(ConnectorMessageReportExportFormat format) {
        return switch (format) {
            case CSV -> csvExporter;
            case JSON -> jsonExporter;
            case XLSX -> xlsxExporter;
        };
    }

    @Nested
    @DisplayName("POST (submit an outbound test message)")
    class SubmitOutboundTestMessage {
        // Real instances returned by the mocked parser (records cannot be mocked reliably).
        private final ConnectorBusinessDomainIdentifier businessDomainIdentifier =
            BusinessDomainIdentifierTestFixtures.createDefaultBusinessDomainIdentifier();
        private final ConnectorMessageBusinessContent businessContent =
            BusinessMessageTestFixtures.createOutboundMessage().businessContent();
        private final List<ConnectorMessageAttachment> attachments =
            List.of(MessageAttachmentTestFixtures.createAttachment());
        private final ConnectorProcessingModeParty fromParty = ConnectorProcessingModeParty
            .builder()
            .identifier("BL")
            .identifierType(PARTY_IDENTIFIER_TYPE)
            .role("GW")
            .roleType(ConnectorPartyRoleType.INITIATOR)
            .build();
        private final ConnectorProcessingModeParty toParty = ConnectorProcessingModeParty
            .builder()
            .identifier("RE")
            .identifierType(PARTY_IDENTIFIER_TYPE)
            .role("GW")
            .roleType(ConnectorPartyRoleType.RESPONDER)
            .build();

        private void stubTestMessageSubmissionSuccess() throws IOException {
            when(restOutboundMessageParser.resolveBusinessDomainIdentifier(any()))
                .thenReturn(businessDomainIdentifier);
            when(restOutboundMessageParser.toBusinessContent(any())).thenReturn(businessContent);
            when(restOutboundMessageParser.toAttachments(any())).thenReturn(attachments);
            when(restOutboundMessageParser.toParty(any(), eq(ConnectorPartyRoleType.INITIATOR)))
                .thenReturn(fromParty);
            when(restOutboundMessageParser.toParty(any(), eq(ConnectorPartyRoleType.RESPONDER)))
                .thenReturn(toParty);

            when(sendTestMessage.execute(any()))
                .thenReturn(BusinessMessageTestFixtures.createOutboundMessage());
        }

        private MockMultipartHttpServletRequestBuilder buildValidTestMessageRequest() {
            var businessContentFile = new MockMultipartFile(
                "businessContent.xmlContent",
                "content.xml",
                MediaType.APPLICATION_XML_VALUE,
                "<content>test</content>".getBytes()
            );

            var businessDocument = new MockMultipartFile(
                "businessContent.businessDocument.document",
                "document.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "%PDF-1.7 test".getBytes()
            );

            return multipart(HttpMethod.POST, URL_TEST_MESSAGE)
                .file(businessContentFile)
                .file(businessDocument)
                .param("businessDomainIdentifier", BUSINESS_DOMAIN_IDENTIFIER)
                .param("backendMessageIdentifier", BACKEND_MESSAGE_IDENTIFIER)
                .param("businessContent.businessDocument.aesType", "SIGNATURE_BASED")
                // AS4 properties — a test message has no /action
                .param("as4Properties.conversationIdentifier", CONVERSATION_IDENTIFIER)
                .param("as4Properties.originalSender", "alice")
                .param("as4Properties.finalRecipient", "bob")
                .param("as4Properties.fromParty.identifier", "BL")
                .param("as4Properties.fromParty.identifierType", PARTY_IDENTIFIER_TYPE)
                .param("as4Properties.fromParty.role", "GW")
                .param("as4Properties.toParty.identifier", "RE")
                .param("as4Properties.toParty.identifierType", PARTY_IDENTIFIER_TYPE)
                .param("as4Properties.toParty.role", "GW");
        }

        @Test
        void should_return_201_when_the_test_message_is_submitted() throws Exception {
            stubTestMessageSubmissionSuccess();

            mockMvc.perform(buildValidTestMessageRequest()
                                .contentType(MediaType.MULTIPART_FORM_DATA))
                   .andExpect(status().isCreated())
                   .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                   .andExpect(jsonPath("$.identifier").isNotEmpty());
        }

        @Test
        void should_build_the_command_from_the_parsed_request_when_the_test_message_is_submitted()
            throws Exception {
            stubTestMessageSubmissionSuccess();

            mockMvc.perform(buildValidTestMessageRequest()
                                .contentType(MediaType.MULTIPART_FORM_DATA))
                   .andExpect(status().isCreated());

            verify(restOutboundMessageParser)
                .resolveBusinessDomainIdentifier(BUSINESS_DOMAIN_IDENTIFIER);

            var captor = ArgumentCaptor.forClass(ConnectorTestBusinessMessageCommand.class);
            verify(sendTestMessage).execute(captor.capture());
            var command = captor.getValue();
            assertThat(command.businessDomainIdentifier()).isEqualTo(businessDomainIdentifier);
            assertThat(command.backendMessageIdentifier()).isEqualTo(BACKEND_MESSAGE_IDENTIFIER);
            assertThat(command.businessContent()).isEqualTo(businessContent);
            assertThat(command.attachments()).isEqualTo(attachments);

            var as4Properties = command.as4PropertiesCommand();
            assertThat(as4Properties.ebmsIdentifier()).isNull();
            assertThat(as4Properties.conversationIdentifier()).isEqualTo(CONVERSATION_IDENTIFIER);
            assertThat(as4Properties.originalSender()).isEqualTo("alice");
            assertThat(as4Properties.finalRecipient()).isEqualTo("bob");
            // fromParty must be resolved as INITIATOR, toParty as RESPONDER
            assertThat(as4Properties.fromParty()).isEqualTo(fromParty);
            assertThat(as4Properties.toParty()).isEqualTo(toParty);
        }

        @Test
        void should_return_409_when_test_message_is_disabled() throws Exception {
            when(restOutboundMessageParser.resolveBusinessDomainIdentifier(any()))
                .thenReturn(businessDomainIdentifier);
            when(restOutboundMessageParser.toBusinessContent(any())).thenReturn(businessContent);
            when(restOutboundMessageParser.toAttachments(any())).thenReturn(attachments);
            when(restOutboundMessageParser.toParty(any(), eq(ConnectorPartyRoleType.INITIATOR)))
                .thenReturn(fromParty);
            when(restOutboundMessageParser.toParty(any(), eq(ConnectorPartyRoleType.RESPONDER)))
                .thenReturn(toParty);

            doThrow(ConnectorC2CTestMessageDisabledException.class)
                .when(sendTestMessage).execute(any());

            mockMvc.perform(
                       buildValidTestMessageRequest()
                           .contentType(MediaType.MULTIPART_FORM_DATA)
                   )
                   .andExpect(status().isConflict());
        }

        @Test
        void should_return_400_when_the_test_message_is_invalid() throws Exception {
            mockMvc.perform(multipart(HttpMethod.POST, URL_TEST_MESSAGE)
                                .contentType(MediaType.MULTIPART_FORM_DATA))
                   .andExpect(status().isBadRequest());

            verifyNoInteractions(sendTestMessage, restOutboundMessageParser);
        }
    }

    @Nested
    @DisplayName("GET (list messages)")
    class ListMessages {
        @Test
        void should_return_200_with_the_paged_messages() {
            var pageResult = ConnectorPageResult.of(
                List.of(BusinessMessageTestFixtures.createConfirmedMessage()), 1, 1, 1
            );

            when(listMessages.execute(any()))
                .thenReturn(pageResult);

            apiClient.get()
                     .uri(uri -> uri.path(URL)
                                    .queryParam("page", "0")
                                    .queryParam("size", "20")
                                    .build())
                     .exchange()
                     .expectStatus().isOk()
                     .expectHeader().contentType(MediaType.APPLICATION_JSON)
                     .expectBody(new ParameterizedTypeReference<ConnectorPageResult<ConnectorMessageDto>>() {
                     })
                     .value(page -> {
                         assertThat(page.totalElements()).isEqualTo(1);
                         assertThat(page.totalPages()).isEqualTo(1);
                         assertThat(page.size()).isEqualTo(1);
                         assertThat(page.content()).hasSize(1);
                     });

            // messages are always listed newest first; no filter was sent
            verify(listMessages).execute(any());
        }
    }

    @Nested
    @DisplayName("GET (retrieve a message)")
    class RetrieveMessage {
        @Test
        void should_return_200_with_the_message() {
            when(retrieveMessage.execute(any()))
                .thenReturn(BusinessMessageTestFixtures.createConfirmedMessage());

            apiClient.get()
                     .uri(URL_MESSAGE_DETAIL.formatted(MESSAGE_ID))
                     .exchange()
                     .expectStatus().isOk()
                     .expectHeader().contentType(MediaType.APPLICATION_JSON)
                     .expectBody(ConnectorMessageDetailDto.class)
                     .value(message -> assertThat(message.identifier()).isEqualTo(MESSAGE_ID));

            verify(retrieveMessage).execute(MESSAGE_ID);
        }

        @Test
        void should_return_404_when_the_message_is_not_found() {
            doThrow(ConnectorMessageNotFoundException.class)
                .when(retrieveMessage).execute(any());

            apiClient.get()
                     .uri(URL_MESSAGE_DETAIL.formatted("unknown-identifier"))
                     .exchange()
                     .expectStatus().isNotFound()
                     .expectHeader().contentType(MediaType.APPLICATION_JSON);
        }
    }

    @Nested
    @DisplayName("GET (retrieve a message's transport steps)")
    class RetrieveTransportSteps {
        @Test
        void should_return_200_with_the_transport_steps() {
            when(retrieveTransportStep.execute(any()))
                .thenReturn(TransportStepTestFixtures.createTransportStepWithEvidenceMessage());

            apiClient.get()
                     .uri(URL_TRANSPORT_STEP.formatted(MESSAGE_ID))
                     .exchange()
                     .expectStatus().isOk()
                     .expectHeader().contentType(MediaType.APPLICATION_JSON)
                     .expectBody(ConnectorMessageTransportStepDto.class)
                     .value(step -> assertThat(step.transportedMessageIdentifier())
                         .isEqualTo(MESSAGE_ID));

            verify(retrieveTransportStep).execute(MESSAGE_ID);
        }

        @Test
        void should_return_404_when_the_message_is_not_found() {
            doThrow(ConnectorMessageTransportStepNotFoundException.class)
                .when(retrieveTransportStep).execute(any());

            apiClient.get()
                     .uri(URL_TRANSPORT_STEP.formatted("unknown-identifier"))
                     .exchange()
                     .expectStatus().isNotFound()
                     .expectHeader().contentType(MediaType.APPLICATION_JSON);
        }
    }

    @Nested
    @DisplayName("GET (message stats)")
    class MessageStats {
        @Test
        void should_return_200_with_the_message_stats() {
            var stats = MessageStatsTestFixtures.createStats();
            when(retrieveMessageStats.execute(any(), any())).thenReturn(stats);

            apiClient.get()
                     .uri(URL_STATS)
                     .exchange()
                     .expectStatus().isOk()
                     .expectHeader().contentType(MediaType.APPLICATION_JSON)
                     .expectBody(ConnectorMessageStats.class)
                     .isEqualTo(stats);
        }
    }

    @Nested
    @DisplayName("GET (message report)")
    class MessageReport {
        @Test
        void should_return_200_with_the_message_report() {
            var summary =
                ConnectorMessageReportSummary.of(MessageReportTestFixtures.createReport());
            when(retrieveMessageReport.execute(any(), any())).thenReturn(summary);

            apiClient.get()
                     .uri(URL_REPORT)
                     .exchange()
                     .expectStatus().isOk()
                     .expectHeader().contentType(MediaType.APPLICATION_JSON)
                     .expectBody(ConnectorMessageReportSummary.class)
                     .isEqualTo(summary);
        }
    }

    @Nested
    @DisplayName("GET (export the message report)")
    class ExportReport {
        @ParameterizedTest
        @EnumSource(ConnectorMessageReportExportFormat.class)
        void should_export_the_report_in_the_requested_format(
            ConnectorMessageReportExportFormat format) {
            var exporter = exporterFor(format);
            var reportSummary =
                ConnectorMessageReportSummary.of(MessageReportTestFixtures.createReport());
            var exportedContent = "dummy-content".getBytes(StandardCharsets.UTF_8);

            when(retrieveMessageReport.execute(any(), any()))
                .thenReturn(reportSummary);
            when(reportExporterFactory.create(format)).thenReturn(exporter);
            when(exporter.export(any())).thenReturn(exportedContent);
            when(exporter.getFormat()).thenReturn(format);

            apiClient.get()
                     .uri(URL_REPORT_EXPORT.formatted(format))
                     .exchange()
                     .expectStatus().isOk()
                     .expectHeader().contentType(MediaType.valueOf(format.getContentType()))
                     .expectHeader().valueEquals(
                         HttpHeaders.CONTENT_LENGTH,
                         exportedContent.length
                     )
                     .expectHeader().valueEquals(
                         HttpHeaders.CONTENT_DISPOSITION,
                         "attachment; filename=connector-message-report." + format.getExtension()
                     )
                     .expectBody(byte[].class).isEqualTo(exportedContent);

            verify(reportExporterFactory).create(format);
            verify(exporter).export(reportSummary);
        }
    }
}
