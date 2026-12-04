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

import eu.ecodex.connector.domain.model.message.ConnectorBusinessMessage;
import eu.ecodex.connector.domain.model.message.ConnectorEvidenceMessage;
import eu.ecodex.connector.domain.model.message.ConnectorMessage;
import eu.ecodex.connector.infrastructure.adapter.out.messaging.AbstractJmsPublisherTest;
import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import eu.ecodex.connector.message.EvidenceMessageTestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jms.JmsException;

@DisplayName("ConnectorJmsBackendLinkPublisher")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod", "DataFlowIssue"})
class ConnectorJmsBackendLinkPublisherTest extends AbstractJmsPublisherTest {
    private ConnectorJmsBackendLinkPublisher publisher() {
        return new ConnectorJmsBackendLinkPublisher(broker.jmsTemplate(), queueProperties);
    }

    @Test
    void should_publish_a_business_message_to_the_backend_delivery_queue() throws Exception {
        var message = BusinessMessageTestFixtures.createInboundMessage();

        var received = publishedOn(BACKEND_DELIVERY, publisher(), (ConnectorMessage) message);

        assertThat(received).isInstanceOf(ConnectorBusinessMessage.class);
        assertThat(received.identifier()).isEqualTo(message.identifier());
        assertThat(received.backendName()).isEqualTo(message.backendName());
        assertThat(received.direction()).isEqualTo(message.direction());
    }

    @Test
    void should_publish_an_evidence_message_to_the_backend_delivery_queue() throws Exception {
        var message = EvidenceMessageTestFixtures.createDeliveryEvidenceMessage();

        var received = publishedOn(BACKEND_DELIVERY, publisher(), (ConnectorMessage) message);

        assertThat(received).isInstanceOf(ConnectorEvidenceMessage.class);
        assertThat(received.identifier()).isEqualTo(message.identifier());
        assertThat(received.transportedEvidences()).hasSameSizeAs(message.transportedEvidences());
    }

    @Test
    void should_not_publish_to_another_queue() {
        publisher().publish(BusinessMessageTestFixtures.createInboundMessage());

        assertThat(broker.receive(BACKEND_DELIVERY)).isNotNull();
        assertOtherQueuesAreEmpty(BACKEND_DELIVERY);
    }

    @Test
    void should_publish_each_message_separately() {
        publisher().publish(BusinessMessageTestFixtures.createInboundMessage());
        publisher().publish(EvidenceMessageTestFixtures.createDeliveryEvidenceMessage());

        assertThat(broker.receive(BACKEND_DELIVERY)).isNotNull();
        assertThat(broker.receive(BACKEND_DELIVERY)).isNotNull();
        assertThat(broker.staysEmpty(BACKEND_DELIVERY)).isTrue();
    }

    @Test
    void should_fail_when_the_broker_is_not_available() throws Exception {
        var message = BusinessMessageTestFixtures.createInboundMessage();
        broker.close();

        assertThatThrownBy(() -> publisher().publish(message)).isInstanceOf(JmsException.class);
    }

    @Test
    void should_refuse_a_missing_message() {
        assertThatNullPointerException().isThrownBy(() -> publisher().publish(null));
    }
}
