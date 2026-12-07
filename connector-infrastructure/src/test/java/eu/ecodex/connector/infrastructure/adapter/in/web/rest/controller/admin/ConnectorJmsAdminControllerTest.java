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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.exception.queue.ConnectorQueueDlqNotSupportedException;
import eu.ecodex.connector.application.exception.queue.ConnectorQueueMessageDeleteException;
import eu.ecodex.connector.application.exception.queue.ConnectorQueueMessageNotFoundException;
import eu.ecodex.connector.application.exception.queue.ConnectorQueueMessageReplayException;
import eu.ecodex.connector.application.exception.queue.ConnectorQueueNotFoundException;
import eu.ecodex.connector.application.port.api.queue.ConnectorDeleteQueueDlqMessage;
import eu.ecodex.connector.application.port.api.queue.ConnectorListQueueMessages;
import eu.ecodex.connector.application.port.api.queue.ConnectorReplayQueueDlqMessage;
import eu.ecodex.connector.application.port.api.queue.ConnectorReplayQueueDlqMessages;
import eu.ecodex.connector.application.port.api.queue.ConnectorRetrieveQueueMessageContent;
import eu.ecodex.connector.application.port.api.queue.ConnectorRetrieveQueuesStats;
import eu.ecodex.connector.application.port.query.paging.ConnectorPageRequest;
import eu.ecodex.connector.application.port.query.paging.ConnectorPageResult;
import eu.ecodex.connector.application.port.query.queue.ConnectorQueueMessage;
import eu.ecodex.connector.application.port.query.queue.ConnectorQueueMessageContent;
import eu.ecodex.connector.application.port.query.queue.ConnectorQueueMessageType;
import eu.ecodex.connector.application.port.query.queue.ConnectorQueueReplayResult;
import eu.ecodex.connector.application.port.query.queue.ConnectorQueueStats;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.AbstractWebMvcTest;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.controller.admin.jms.ConnectorJmsAdminController;
import eu.ecodex.connector.queue.QueuesTestFixtures;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@DisplayName("ConnectorJmsAdminController")
@WebMvcTest(ConnectorJmsAdminController.class)
public class ConnectorJmsAdminControllerTest extends AbstractWebMvcTest {
    private static final String BASE_URL = "/api/v1/admin/jms/queues/stats";

    @MockitoBean
    private ConnectorRetrieveQueuesStats retrieveQueuesStats;
    @MockitoBean
    private ConnectorListQueueMessages listQueueMessages;
    @MockitoBean
    private ConnectorRetrieveQueueMessageContent retrieveQueueMessageContent;

    @MockitoBean
    private ConnectorReplayQueueDlqMessages replayQueueDlqMessages;
    @MockitoBean
    private ConnectorReplayQueueDlqMessage replayQueueDlqMessage;
    @MockitoBean
    private ConnectorDeleteQueueDlqMessage deleteQueueDlqMessage;

    @Nested
    @DisplayName("retrieving the queues statistics")
    class QueueStats {
        @Test
        void should_return_200_with_the_queue_stats() {
            when(retrieveQueuesStats.execute())
                .thenReturn(List.of(QueuesTestFixtures.createQueueStats()));

            apiClient.get()
                     .uri(BASE_URL)
                     .exchange()
                     .expectStatus()
                     .isOk()
                     .expectHeader()
                     .contentType(MediaType.APPLICATION_JSON)
                     .expectBody(new ParameterizedTypeReference<List<ConnectorQueueStats>>() { })
                     .value(stats -> assertThat(stats)
                         .singleElement()
                         .extracting(
                             ConnectorQueueStats::queueName,
                             ConnectorQueueStats::queueDescription,
                             ConnectorQueueStats::pendingCount,
                             ConnectorQueueStats::dlqCount
                         )
                         .containsExactly(
                             "connector.queues.outbound-message-staging-queue",
                             "Staging area for outbound messages awaiting processing",
                             0L,
                             1L
                         ));
        }
    }

    @Nested
    @DisplayName("listing the messages of a queue or of its DLQ")
    class ListMessages {
        @Test
        void should_return_200_with_the_dlq_messages_of_a_queue() {
            var message = new ConnectorQueueMessage(
                "ID:1",
                Instant.parse("2026-11-19T10:00:00Z"),
                null,
                ConnectorQueueMessageType.MAP,
                true,
                6,
                "Exceeded redelivery policy",
                Map.of("JMSXDeliveryCount", "6")
            );
            when(listQueueMessages.execute(
                eq("connector.queues.backend-delivery-queue"),
                eq(true), any(ConnectorPageRequest.class)
            )).thenReturn(ConnectorPageResult.of(List.of(message), 20, 1, 1));

            apiClient.get()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/messages")
                                    .queryParam("queue", "connector.queues.backend-delivery-queue")
                                    .queryParam("dlq", "true")
                                    .build())
                     .exchange()
                     .expectStatus().isOk()
                     .expectBody(new ParameterizedTypeReference<ConnectorPageResult<ConnectorQueueMessage>>() { })
                     .value(page -> {
                         assertThat(page.content())
                             .singleElement()
                             .extracting(
                                 ConnectorQueueMessage::messageId,
                                 ConnectorQueueMessage::messageType,
                                 ConnectorQueueMessage::deliveryCount,
                                 ConnectorQueueMessage::failureCause
                             )
                             .containsExactly(
                                 "ID:1",
                                 ConnectorQueueMessageType.MAP,
                                 6,
                                 "Exceeded redelivery policy"
                             );
                         assertThat(page.totalElements()).isEqualTo(1);
                     });
        }

        @Test
        void should_return_404_when_the_queue_is_not_monitored() {
            when(listQueueMessages.execute(
                eq("unknown"), eq(true), any(ConnectorPageRequest.class)
            )).thenThrow(new ConnectorQueueNotFoundException("unknown"));

            apiClient.get()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/messages")
                                    .queryParam("queue", "unknown")
                                    .queryParam("dlq", "true")
                                    .build())
                     .exchange()
                     .expectStatus().isNotFound();
        }

        @Test
        void should_return_200_with_the_pending_messages_of_a_queue() {
            var message = new ConnectorQueueMessage(
                "ID:2",
                Instant.parse("2026-11-19T10:00:00Z"),
                null,
                ConnectorQueueMessageType.TEXT,
                false,
                1,
                null,
                Map.of()
            );
            when(listQueueMessages.execute(
                eq("connector.queues.backend-delivery-queue"),
                eq(false), any(ConnectorPageRequest.class)
            )).thenReturn(ConnectorPageResult.of(List.of(message), 20, 1, 1));

            apiClient.get()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/messages")
                                    .queryParam("queue", "connector.queues.backend-delivery-queue")
                                    .build())
                     .exchange()
                     .expectStatus().isOk()
                     .expectBody(new ParameterizedTypeReference<ConnectorPageResult<ConnectorQueueMessage>>() { })
                     .value(page -> {
                         assertThat(page.content())
                             .singleElement()
                             .extracting(
                                 ConnectorQueueMessage::messageId,
                                 ConnectorQueueMessage::messageType
                             )
                             .containsExactly("ID:2", ConnectorQueueMessageType.TEXT);
                         assertThat(page.totalElements()).isEqualTo(1);
                     });
        }

        @Test
        void should_return_404_for_pending_messages_of_a_queue_which_is_not_monitored() {
            when(listQueueMessages.execute(
                eq("unknown"),
                eq(false), any(ConnectorPageRequest.class)
            )).thenThrow(new ConnectorQueueNotFoundException("unknown"));

            apiClient.get()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/messages")
                                    .queryParam("queue", "unknown")
                                    .build())
                     .exchange()
                     .expectStatus().isNotFound();
        }
    }

    @Nested
    @DisplayName("reading one message with its body")
    class ReadMessage {
        @Test
        void should_return_200_with_the_body_of_a_dlq_message() {
            var message = new ConnectorQueueMessage(
                "ID:1",
                Instant.parse("2026-11-19T10:00:00Z"),
                null,
                ConnectorQueueMessageType.TEXT,
                true,
                6,
                "Exceeded redelivery policy",
                Map.of()
            );
            when(retrieveQueueMessageContent.execute(
                "connector.queues.backend-delivery-queue",
                "ID:1", true
            ))
                .thenReturn(new ConnectorQueueMessageContent(message, Map.of("a", 1), null, false));

            apiClient.get()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/messages/{id}")
                                    .queryParam("queue", "connector.queues.backend-delivery-queue")
                                    .queryParam("dlq", "true")
                                    .build("ID:1"))
                     .exchange()
                     .expectStatus().isOk()
                     .expectBody(ConnectorQueueMessageContent.class)
                     .value(content -> {
                         assertThat(content.message().messageId()).isEqualTo("ID:1");
                         assertThat(content.message().failureCause())
                             .isEqualTo("Exceeded redelivery policy");
                         assertThat(content.payload()).containsEntry("a", 1);
                         assertThat(content.text()).isNull();
                         assertThat(content.truncated()).isFalse();
                     });
        }

        @Test
        void should_look_in_the_queue_itself_by_default() {
            var message = new ConnectorQueueMessage(
                "ID:2", null, null, ConnectorQueueMessageType.MAP, false, 0, null, Map.of()
            );
            when(retrieveQueueMessageContent.execute("q", "ID:2", false))
                .thenReturn(new ConnectorQueueMessageContent(
                    message,
                    Map.of("k", "v"),
                    null,
                    false
                ));

            apiClient.get()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/messages/{id}")
                                    .queryParam("queue", "q")
                                    .build("ID:2"))
                     .exchange()
                     .expectStatus().isOk()
                     .expectBody(ConnectorQueueMessageContent.class)
                     .value(content -> assertThat(content.payload()).containsEntry("k", "v"));
        }

        @Test
        void should_return_404_when_the_message_is_not_found() {
            when(retrieveQueueMessageContent.execute("q", "ID:1", true))
                .thenThrow(new ConnectorQueueMessageNotFoundException("q", "ID:1"));

            apiClient.get()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/messages/{id}")
                                    .queryParam("queue", "q")
                                    .queryParam("dlq", "true")
                                    .build("ID:1"))
                     .exchange()
                     .expectStatus().isNotFound();
        }

        @Test
        void should_return_404_when_the_queue_is_not_monitored() {
            when(retrieveQueueMessageContent.execute("unknown", "ID:1", false))
                .thenThrow(new ConnectorQueueNotFoundException("unknown"));

            apiClient.get()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/messages/{id}")
                                    .queryParam("queue", "unknown")
                                    .build("ID:1"))
                     .exchange()
                     .expectStatus().isNotFound();
        }
    }

    @Nested
    @DisplayName("replaying a list of DLQ messages")
    class ListReplay {
        @Test
        void should_replay_the_dlq_messages_of_a_queue() {
            when(replayQueueDlqMessages.execute(
                "connector.queues.backend-delivery-queue", List.of("ID:1", "ID:2")
            )).thenReturn(new ConnectorQueueReplayResult(
                List.of("ID:1"),
                List.of("ID:2"),
                List.of()
            ));

            apiClient.post()
                     .uri("/api/v1/admin/jms/queues/dlq/replay")
                     .contentType(MediaType.APPLICATION_JSON)
                     .body("""
                               {"queue": "connector.queues.backend-delivery-queue",
                                "messageIds": ["ID:1", "ID:2"]}
                               """)
                     .exchange()
                     .expectStatus().isOk()
                     .expectBody(ConnectorQueueReplayResult.class)
                     .value(result -> {
                         assertThat(result.replayed()).containsExactly("ID:1");
                         assertThat(result.notFound()).containsExactly("ID:2");
                         assertThat(result.failed()).isEmpty();
                     });
        }

        @Test
        void should_return_400_when_no_message_identifier_is_given() {
            apiClient.post()
                     .uri("/api/v1/admin/jms/queues/dlq/replay")
                     .contentType(MediaType.APPLICATION_JSON)
                     .body("{\"queue\": \"q\", \"messageIds\": []}")
                     .exchange()
                     .expectStatus().isBadRequest();
        }

        @Test
        void should_return_400_when_the_dlq_of_the_queue_is_not_managed() {
            when(replayQueueDlqMessages.execute(
                eq("domibus.backend.jms.inQueue"),
                anyList()
            )).thenThrow(new ConnectorQueueDlqNotSupportedException("domibus.backend.jms.inQueue"));

            apiClient.post()
                     .uri("/api/v1/admin/jms/queues/dlq/replay")
                     .contentType(MediaType.APPLICATION_JSON)
                     .body("""
                               {"queue": "domibus.backend.jms.inQueue", "messageIds": ["ID:1"]}
                               """)
                     .exchange()
                     .expectStatus().isBadRequest();
        }
    }

    @Nested
    @DisplayName("replaying one DLQ message")
    class SingleReplay {
        @Test
        void should_replay_one_dlq_message() {
            apiClient.post()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/dlq/messages/{id}/replay")
                                    .queryParam("queue", "connector.queues.backend-delivery-queue")
                                    .build("ID:host-1:1:1:1:1"))
                     .exchange()
                     .expectStatus().isNoContent();

            verify(replayQueueDlqMessage).execute(
                "connector.queues.backend-delivery-queue", "ID:host-1:1:1:1:1"
            );
        }

        @Test
        void should_return_404_when_the_message_is_not_in_the_dlq() {
            doThrow(new ConnectorQueueMessageNotFoundException("q", "ID:1"))
                .when(replayQueueDlqMessage).execute("q", "ID:1");

            apiClient.post()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/dlq/messages/{id}/replay")
                                    .queryParam("queue", "q")
                                    .build("ID:1"))
                     .exchange()
                     .expectStatus().isNotFound();
        }

        @Test
        void should_return_409_when_the_message_could_not_be_replayed() {
            doThrow(new ConnectorQueueMessageReplayException("q", "ID:1"))
                .when(replayQueueDlqMessage).execute("q", "ID:1");

            apiClient.post()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/dlq/messages/{id}/replay")
                                    .queryParam("queue", "q")
                                    .build("ID:1"))
                     .exchange()
                     .expectStatus().isEqualTo(HttpStatus.CONFLICT);
        }
    }

    @Nested
    @DisplayName("deleting one DLQ message")
    class Delete {
        @Test
        void should_delete_one_dlq_message() {
            apiClient.delete()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/dlq/messages/{id}")
                                    .queryParam("queue", "connector.queues.backend-delivery-queue")
                                    .build("ID:host-1:1:1:1:1"))
                     .exchange()
                     .expectStatus().isNoContent();

            verify(deleteQueueDlqMessage).execute(
                "connector.queues.backend-delivery-queue", "ID:host-1:1:1:1:1"
            );
        }

        @Test
        void should_return_404_when_deleting_a_message_which_is_not_in_the_dlq() {
            doThrow(new ConnectorQueueMessageNotFoundException("q", "ID:1"))
                .when(deleteQueueDlqMessage).execute("q", "ID:1");

            apiClient.delete()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/dlq/messages/{id}")
                                    .queryParam("queue", "q")
                                    .build("ID:1"))
                     .exchange()
                     .expectStatus().isNotFound();
        }

        @Test
        void should_return_400_when_deleting_from_a_dlq_which_is_not_managed() {
            doThrow(new ConnectorQueueDlqNotSupportedException("domibus.backend.jms.inQueue"))
                .when(deleteQueueDlqMessage).execute("domibus.backend.jms.inQueue", "ID:1");

            apiClient.delete()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/dlq/messages/{id}")
                                    .queryParam("queue", "domibus.backend.jms.inQueue")
                                    .build("ID:1"))
                     .exchange()
                     .expectStatus().isBadRequest();
        }

        @Test
        void should_return_409_when_the_message_could_not_be_deleted() {
            doThrow(new ConnectorQueueMessageDeleteException(
                "q",
                "ID:1",
                new RuntimeException("x")
            ))
                .when(deleteQueueDlqMessage).execute("q", "ID:1");

            apiClient.delete()
                     .uri(uri -> uri.path("/api/v1/admin/jms/queues/dlq/messages/{id}")
                                    .queryParam("queue", "q")
                                    .build("ID:1"))
                     .exchange()
                     .expectStatus().isEqualTo(HttpStatus.CONFLICT);
        }
    }
}
