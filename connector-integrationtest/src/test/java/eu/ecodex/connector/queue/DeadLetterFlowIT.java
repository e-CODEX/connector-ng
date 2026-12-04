/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.queue;

import static org.assertj.core.api.Assertions.assertThat;

import eu.ecodex.connector.AbstractBackendPullIntegrationTest;
import jakarta.jms.MapMessage;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Dead letter flow")
public class DeadLetterFlowIT extends AbstractBackendPullIntegrationTest {
    /**
     * The dead letter queue of the embedded broker, which has a single one for all the queues.
     * The production broker has one for each queue (see {@code docker/activemq/conf/activemq.xml}).
     */
    private static final String DEAD_LETTER_QUEUE = "ActiveMQ.DLQ";

    @Test
    void should_dead_letter_a_gateway_reply_which_matches_no_message() throws Exception {
        jmsTemplate.send(queueProperties.gatewaySubmissionReplyQueue(), session -> {
            var reply = session.createMapMessage();
            reply.setStringProperty("messageId", "unknown@connector.ecodex.eu");
            return reply;
        });

        var deadLettered = receive(DEAD_LETTER_QUEUE);

        assertThat(deadLettered).isInstanceOf(MapMessage.class);
        assertThat(deadLettered.getStringProperty("messageId"))
            .isEqualTo("unknown@connector.ecodex.eu");
        assertThat(receive(queueProperties.gatewaySubmissionReplyQueue(), Duration.ofSeconds(1)))
            .isNull();
    }

    @Test
    void should_dead_letter_a_gateway_reply_without_message_identifier() throws Exception {
        jmsTemplate.send(
            queueProperties.gatewaySubmissionReplyQueue(), session -> session.createMapMessage()
        );

        assertThat(receive(DEAD_LETTER_QUEUE)).isInstanceOf(MapMessage.class);
    }
}
