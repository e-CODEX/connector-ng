/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.messaging.inbound;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.ecodex.connector.infrastructure.adapter.out.messaging.AbstractJmsPublisherTest;
import eu.ecodex.connector.message.EvidenceMessageTestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.jms.JmsException;

@DisplayName("ConnectorJmsInboundEvidenceTriggerPublisher")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod", "DataFlowIssue"})
class ConnectorJmsInboundEvidenceTriggerPublisherTest extends AbstractJmsPublisherTest {
    private ConnectorJmsInboundEvidenceTriggerPublisher publisher() {
        return new ConnectorJmsInboundEvidenceTriggerPublisher(
            broker.jmsTemplate(),
            queueProperties
        );
    }

    @Test
    void should_publish_to_the_inbound_evidence_trigger_queue() throws Exception {
        var message = EvidenceMessageTestFixtures.createDeliveryEvidenceMessage();

        var received = publishedOn(INBOUND_EVIDENCE, publisher(), message);

        assertThat(received.identifier()).isEqualTo(message.identifier());
        assertThat(received.transportedEvidences()).hasSameSizeAs(message.transportedEvidences());
        assertThat(received.transportedEvidences().getFirst().content())
            .isEqualTo(message.transportedEvidences().getFirst().content());
    }

    @Test
    void should_not_publish_to_another_queue() {
        publisher().publish(EvidenceMessageTestFixtures.createDeliveryEvidenceMessage());

        assertThat(broker.receive(INBOUND_EVIDENCE)).isNotNull();
        assertOtherQueuesAreEmpty(INBOUND_EVIDENCE);
    }

    @Test
    void should_publish_each_message_separately() {
        publisher().publish(EvidenceMessageTestFixtures.createDeliveryEvidenceMessage());
        publisher().publish(EvidenceMessageTestFixtures.createDeliveryEvidenceMessage());

        assertThat(broker.receive(INBOUND_EVIDENCE)).isNotNull();
        assertThat(broker.receive(INBOUND_EVIDENCE)).isNotNull();
        assertThat(broker.staysEmpty(INBOUND_EVIDENCE)).isTrue();
    }

    @Test
    void should_fail_when_the_broker_is_not_available() throws Exception {
        var message = EvidenceMessageTestFixtures.createDeliveryEvidenceMessage();
        broker.close();

        assertThatThrownBy(() -> publisher().publish(message)).isInstanceOf(JmsException.class);
    }

    @Test
    void should_refuse_a_missing_message() {
        assertThatNullPointerException().isThrownBy(() -> publisher().publish(null));
    }
}
