/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.ecodex.connector.domain.model.message.ConnectorMessageResolvedEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jms.JmsException;

@DisplayName("ConnectorJmsResolvedMessagePublisher")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod", "DataFlowIssue"})
class ConnectorJmsResolvedMessagePublisherTest extends AbstractJmsPublisherTest {
    private ConnectorJmsResolvedMessagePublisher publisher() {
        return new ConnectorJmsResolvedMessagePublisher(broker.jmsTemplate(), queueProperties);
    }

    @Test
    void should_publish_to_the_resolved_message_cleanup_queue() throws Exception {
        var message = new ConnectorMessageResolvedEvent("message-1");

        var received = publishedOn(RESOLVED_CLEANUP, publisher(), message);

        assertThat(received).isEqualTo(message);
    }

    @Test
    void should_not_publish_to_another_queue() {
        publisher().publish(new ConnectorMessageResolvedEvent("message-1"));

        assertThat(broker.receive(RESOLVED_CLEANUP)).isNotNull();
        assertOtherQueuesAreEmpty(RESOLVED_CLEANUP);
    }

    @Test
    void should_publish_each_message_separately() {
        publisher().publish(new ConnectorMessageResolvedEvent("message-1"));
        publisher().publish(new ConnectorMessageResolvedEvent("message-1"));

        assertThat(broker.receive(RESOLVED_CLEANUP)).isNotNull();
        assertThat(broker.receive(RESOLVED_CLEANUP)).isNotNull();
        assertThat(broker.staysEmpty(RESOLVED_CLEANUP)).isTrue();
    }

    @Test
    void should_fail_when_the_broker_is_not_available() throws Exception {
        var message = new ConnectorMessageResolvedEvent("message-1");
        broker.close();

        assertThatThrownBy(() -> publisher().publish(message)).isInstanceOf(JmsException.class);
    }

    @Test
    void should_refuse_a_missing_message() {
        assertThatNullPointerException().isThrownBy(() -> publisher().publish(null));
    }
}
