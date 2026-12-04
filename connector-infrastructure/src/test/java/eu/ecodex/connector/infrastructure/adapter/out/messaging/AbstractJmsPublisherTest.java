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

import eu.ecodex.connector.application.port.spi.ConnectorMessageEventPublisher;
import eu.ecodex.connector.domain.model.ConnectorPublishable;
import eu.ecodex.connector.infrastructure.config.property.ConnectorQueueProperties;
import eu.ecodex.connector.infrastructure.jms.EmbeddedJmsBroker;
import jakarta.jms.TextMessage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import tools.jackson.databind.ObjectMapper;

/**
 * Base of the tests of the JMS publishers: each test gets its own in-memory ActiveMQ broker and
 * queue names, which are all different, so that a message sent to the wrong queue is noticed.
 */
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
public abstract class AbstractJmsPublisherTest {
    protected static final String OUTBOUND_STAGING = "outbound.staging";
    protected static final String OUTBOUND_PROCESSING = "outbound.processing";
    protected static final String OUTBOUND_EVIDENCE = "outbound.evidence";
    protected static final String INBOUND_STAGING = "inbound.staging";
    protected static final String INBOUND_PROCESSING = "inbound.processing";
    protected static final String INBOUND_EVIDENCE = "inbound.evidence";
    protected static final String BACKEND_DELIVERY = "backend.delivery";
    protected static final String GATEWAY_SUBMISSION = "gateway.submission";
    protected static final String RESOLVED_CLEANUP = "resolved.cleanup";

    protected final ConnectorQueueProperties queueProperties = new ConnectorQueueProperties(
        OUTBOUND_STAGING,
        OUTBOUND_PROCESSING,
        OUTBOUND_EVIDENCE,
        INBOUND_STAGING,
        INBOUND_PROCESSING,
        INBOUND_EVIDENCE,
        BACKEND_DELIVERY,
        GATEWAY_SUBMISSION,
        "gateway.reply",
        "gateway.reception",
        RESOLVED_CLEANUP
    );
    private final ObjectMapper objectMapper = new ObjectMapper();
    protected EmbeddedJmsBroker broker;

    @BeforeEach
    protected void startTheBroker() {
        broker = new EmbeddedJmsBroker();
    }

    @AfterEach
    protected void stopTheBroker() throws Exception {
        broker.close();
    }

    /**
     * Publishes the object, then checks that it is the only message of the queue, that it is sent
     * as JSON with the type of the object, and converts it back the way a listener receives it.
     *
     * @return the object read back from the queue
     */
    protected <T extends ConnectorPublishable> T publishedOn(
        String queue, ConnectorMessageEventPublisher<T> publisher, T published) throws Exception {
        publisher.publish(published);

        var received = broker.receive(queue);
        assertThat(received).isInstanceOf(TextMessage.class);
        var text = (TextMessage) received;
        assertThat(text.getStringProperty("_type")).isEqualTo(published.getClass().getName());
        assertThat(objectMapper.readTree(text.getText()).isObject()).isTrue();
        assertThat(broker.staysEmpty(queue)).isTrue();

        var converted = broker.jmsTemplate().getMessageConverter().fromMessage(text);
        assertThat(converted).isInstanceOf(published.getClass());
        @SuppressWarnings("unchecked")
        var result = (T) converted;

        return result;
    }

    /**
     * Checks that the queues, except the given one, are still empty.
     */
    protected void assertOtherQueuesAreEmpty(String queue) {
        for (var other : new String[]{
            OUTBOUND_STAGING,
            OUTBOUND_PROCESSING,
            OUTBOUND_EVIDENCE,
            INBOUND_STAGING,
            INBOUND_PROCESSING,
            INBOUND_EVIDENCE,
            BACKEND_DELIVERY,
            GATEWAY_SUBMISSION,
            RESOLVED_CLEANUP
        }) {
            if (!other.equals(queue)) {
                assertThat(broker.staysEmpty(other)).as("queue " + other).isTrue();
            }
        }
    }
}
