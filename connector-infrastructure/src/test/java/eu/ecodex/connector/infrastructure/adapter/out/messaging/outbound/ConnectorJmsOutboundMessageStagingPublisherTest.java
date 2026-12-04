/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.messaging.outbound;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.ecodex.connector.infrastructure.adapter.out.messaging.AbstractJmsPublisherTest;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jms.JmsException;

@DisplayName("ConnectorJmsOutboundMessageStagingPublisher")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod", "DataFlowIssue"})
class ConnectorJmsOutboundMessageStagingPublisherTest extends AbstractJmsPublisherTest {
    private ConnectorJmsOutboundMessageStagingPublisher publisher() {
        return new ConnectorJmsOutboundMessageStagingPublisher(
            broker.jmsTemplate(),
            queueProperties
        );
    }

    @Test
    void should_publish_to_the_outbound_message_staging_queue() throws Exception {
        var message = BusinessMessageTestFixtures.createOutboundMessage();

        var received = publishedOn(OUTBOUND_STAGING, publisher(), message);

        assertThat(received.identifier()).isEqualTo(message.identifier());
        assertThat(received.backendName()).isEqualTo(message.backendName());
        assertThat(received.direction()).isEqualTo(message.direction());
    }

    @Test
    void should_not_publish_to_another_queue() {
        publisher().publish(BusinessMessageTestFixtures.createOutboundMessage());

        assertThat(broker.receive(OUTBOUND_STAGING)).isNotNull();
        assertOtherQueuesAreEmpty(OUTBOUND_STAGING);
    }

    @Test
    void should_publish_each_message_separately() {
        publisher().publish(BusinessMessageTestFixtures.createOutboundMessage());
        publisher().publish(BusinessMessageTestFixtures.createOutboundMessage());

        assertThat(broker.receive(OUTBOUND_STAGING)).isNotNull();
        assertThat(broker.receive(OUTBOUND_STAGING)).isNotNull();
        assertThat(broker.staysEmpty(OUTBOUND_STAGING)).isTrue();
    }

    @Test
    void should_fail_when_the_broker_is_not_available() throws Exception {
        var message = BusinessMessageTestFixtures.createOutboundMessage();
        broker.close();

        assertThatThrownBy(() -> publisher().publish(message)).isInstanceOf(JmsException.class);
    }

    @Test
    void should_refuse_a_missing_message() {
        assertThatNullPointerException().isThrownBy(() -> publisher().publish(null));
    }
}
