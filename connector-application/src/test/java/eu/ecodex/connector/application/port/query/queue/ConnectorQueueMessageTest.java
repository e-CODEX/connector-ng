/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.query.queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Queue messages")
class ConnectorQueueMessageTest {
    private static ConnectorQueueMessage message(Map<String, String> properties) {
        return new ConnectorQueueMessage(
            "ID:1", Instant.EPOCH, "correlation", ConnectorQueueMessageType.TEXT,
            true, 3, "cause", properties
        );
    }

    @Nested
    @DisplayName("ConnectorQueueMessage")
    class QueueMessage {
        @Test
        void should_treat_missing_properties_as_empty() {
            assertThat(message(null).properties()).isEmpty();
        }

        @Test
        void should_not_change_when_the_given_properties_change() {
            var properties = new HashMap<>(Map.of("key", "value"));

            var message = message(properties);
            properties.put("other", "value");

            assertThat(message.properties()).containsOnly(Map.entry("key", "value"));
            assertThatThrownBy(() -> message.properties().put("x", "y"))
                .isInstanceOf(UnsupportedOperationException.class);
        }

        @Test
        void should_keep_the_values_of_the_message() {
            var message = message(Map.of());

            assertThat(message.messageId()).isEqualTo("ID:1");
            assertThat(message.timestamp()).isEqualTo(Instant.EPOCH);
            assertThat(message.correlationId()).isEqualTo("correlation");
            assertThat(message.messageType()).isEqualTo(ConnectorQueueMessageType.TEXT);
            assertThat(message.redelivered()).isTrue();
            assertThat(message.deliveryCount()).isEqualTo(3);
            assertThat(message.failureCause()).isEqualTo("cause");
        }
    }

    @Nested
    @DisplayName("ConnectorQueueMessageContent")
    class QueueMessageContent {
        @Test
        void should_keep_a_missing_payload_as_null() {
            var content = new ConnectorQueueMessageContent(message(Map.of()), null, "text", false);

            assertThat(content.payload()).isNull();
            assertThat(content.text()).isEqualTo("text");
            assertThat(content.truncated()).isFalse();
        }

        @Test
        void should_copy_the_payload_keeping_its_order() {
            var payload = new LinkedHashMap<String, Object>();
            payload.put("b", 1);
            payload.put("a", 2);

            var content = new ConnectorQueueMessageContent(message(Map.of()), payload, null, true);
            payload.put("c", 3);

            assertThat(content.payload()).containsExactly(
                Map.entry("b", 1), Map.entry("a", 2)
            );
            assertThat(content.truncated()).isTrue();
        }

        @Test
        void should_not_let_the_payload_be_modified() {
            var content = new ConnectorQueueMessageContent(
                message(Map.of()), Map.of("a", 1), null, false
            );

            assertThatThrownBy(() -> content.payload().put("b", 2))
                .isInstanceOf(UnsupportedOperationException.class);
        }
    }

    @Nested
    @DisplayName("ConnectorQueueStats")
    class QueueStats {
        @Test
        void should_hold_the_counts_of_a_queue() {
            var stats = ConnectorQueueStats.of(
                "queue", "description", 5, 2, ConnectorMonitoredQueueCategory.GATEWAY
            );

            assertThat(stats.queueName()).isEqualTo("queue");
            assertThat(stats.queueDescription()).isEqualTo("description");
            assertThat(stats.pendingCount()).isEqualTo(5);
            assertThat(stats.dlqCount()).isEqualTo(2);
            assertThat(stats.category()).isEqualTo(ConnectorMonitoredQueueCategory.GATEWAY);
        }
    }
}
