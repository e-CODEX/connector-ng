/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector;

import static org.awaitility.Awaitility.await;

import eu.ecodex.connector.infrastructure.config.property.ConnectorQueueProperties;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.Message;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.apache.activemq.broker.BrokerRegistry;
import org.apache.activemq.broker.BrokerService;
import org.apache.activemq.command.ActiveMQQueue;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Starts the application with its JMS listeners, so that a message sent to a queue is consumed
 * and processed as it is in production. The tests of the message flows extend it: they send a
 * message to the first queue of a flow, wait for what the listeners do, and check the database
 * and the queues which follow.
 *
 * <p>The application has a broker of its own, so that no listener of another cached application
 * context of the test run consumes its messages. The queues are emptied before each test.
 *
 * <p>The backend is polled by the tests (see {@code application-jms-flow.properties}), as no
 * backend listens on the address it would be pushed to.
 */
@ActiveProfiles("jms-flow")
public abstract class AbstractJmsIntegrationTest extends AbstractApplicationIntegrationTest {
    /**
     * How long a test waits for the listeners to process a message.
     */
    protected static final Duration PROCESSING_TIMEOUT = Duration.ofSeconds(30);

    private static final String BROKER_NAME = "it-flows-" + UUID.randomUUID();
    private static final Duration QUIET_PERIOD = Duration.ofMillis(500);
    private static final Duration DRAIN_TIMEOUT = Duration.ofMillis(200);

    @Autowired
    protected ConnectorQueueProperties queueProperties;
    @Autowired
    protected JmsTemplate jmsTemplate;
    @Autowired
    private ConnectionFactory connectionFactory;

    @DynamicPropertySource
    static void registerBroker(DynamicPropertyRegistry registry) {
        registry.add(
            "spring.activemq.broker-url",
            () -> "vm://" + BROKER_NAME + "?broker.persistent=false&broker.useJmx=false"
        );
    }

    /**
     * Waits until no message of the application is queued or being processed, so that the
     * database is not cleaned behind the back of a listener which still works on a message of the
     * test: it would fail on the missing rows and the message would be delivered again.
     */
    @AfterEach
    void awaitTheListeners() {
        var broker = BrokerRegistry.getInstance().lookup(BROKER_NAME);
        await("the listeners have processed the messages")
            .atMost(PROCESSING_TIMEOUT)
            .during(QUIET_PERIOD)
            .ignoreExceptions()
            .until(() -> allIdle(broker));
    }

    @BeforeEach
    void emptyTheQueues() {
        for (var queue : queuesWithoutListener()) {
            drain(queue);
        }
    }

    /**
     * Receives a message of a queue, waiting for it at most the given time.
     *
     * @param queue   the name of the queue
     * @param timeout how long to wait
     *
     * @return the message, or {@code null} when none arrived in time
     */
    protected Message receive(String queue, Duration timeout) {
        var template = new JmsTemplate(connectionFactory);
        template.setReceiveTimeout(timeout.toMillis());
        return template.receive(queue);
    }

    /**
     * Receives a message of a queue, waiting for it as long as the listeners may need.
     *
     * @param queue the name of the queue
     *
     * @return the message, or {@code null} when none arrived in time
     */
    protected Message receive(String queue) {
        return receive(queue, PROCESSING_TIMEOUT);
    }

    private List<String> listenerQueues() {
        return List.of(
            queueProperties.outboundMessageStagingQueue(),
            queueProperties.outboundMessageProcessingQueue(),
            queueProperties.outboundEvidenceTriggerQueue(),
            queueProperties.inboundMessageStagingQueue(),
            queueProperties.inboundMessageProcessingQueue(),
            queueProperties.inboundEvidenceTriggerQueue(),
            queueProperties.backendDeliveryQueue(),
            queueProperties.gatewaySubmissionReplyQueue(),
            queueProperties.gatewayReceptionQueue()
        );
    }

    private boolean allIdle(BrokerService broker) throws Exception {
        for (var queue : listenerQueues()) {
            var statistics =
                broker.getDestination(new ActiveMQQueue(queue)).getDestinationStatistics();
            if (statistics.getMessages().getCount() != 0
                || statistics.getInflight().getCount() != 0) {
                return false;
            }
        }
        return true;
    }

    private List<String> queuesWithoutListener() {
        return List.of(
            queueProperties.gatewaySubmissionQueue(),
            "ActiveMQ.DLQ"
        );
    }

    private void drain(String queue) {
        while (receive(queue, DRAIN_TIMEOUT) != null) {
            // the message is dropped
        }
    }
}
