/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.jms;

import eu.ecodex.connector.infrastructure.config.JmsConfig;
import jakarta.jms.Message;
import java.time.Duration;
import java.util.UUID;
import org.apache.activemq.ActiveMQConnectionFactory;
import org.apache.activemq.broker.BrokerService;
import org.springframework.jms.core.JmsTemplate;

/**
 * An in-memory ActiveMQ broker for the tests of the JMS adapters, so that they can send and read
 * real messages without Docker.
 *
 * <p>Each instance starts its own broker, which is not shared with any other test, and stops it
 * when it is closed. The {@link JmsTemplate} is the one of the application: it is built by
 * {@link JmsConfig}, with the same message converter.
 */
public final class EmbeddedJmsBroker implements AutoCloseable {
    private static final Duration RECEIVE_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration ABSENCE_TIMEOUT = Duration.ofMillis(300);

    private final BrokerService broker = new BrokerService();
    private final JmsTemplate jmsTemplate;

    public EmbeddedJmsBroker() {
        var name = "test-broker-" + UUID.randomUUID();
        broker.setBrokerName(name);
        broker.setPersistent(false);
        broker.setUseJmx(false);
        broker.setUseShutdownHook(false);

        try {
            broker.start();
            broker.waitUntilStarted();
        } catch (Exception e) {
            throw new IllegalStateException("Cannot start the embedded JMS broker", e);
        }

        // create=false: the broker above is the one used, and it is never created implicitly,
        // which would stop it as soon as the last connection closes.
        var connectionFactory = new ActiveMQConnectionFactory("vm://%s?create=false".formatted(name));
        var config = new JmsConfig();
        this.jmsTemplate = config.jmsTemplate(connectionFactory, config.jacksonConverter());
    }

    /**
     * The template of the application, connected to this broker.
     *
     * @return the template to give to the adapter under test
     */
    public JmsTemplate jmsTemplate() {
        return jmsTemplate;
    }

    /**
     * Waits for the next message of a queue.
     *
     * @param queue the name of the queue
     *
     * @return the message, or {@code null} when none arrived in five seconds
     */
    public Message receive(String queue) {
        return receive(queue, RECEIVE_TIMEOUT);
    }

    private Message receive(String queue, Duration timeout) {
        var previous = jmsTemplate.getReceiveTimeout();
        jmsTemplate.setReceiveTimeout(timeout.toMillis());

        try {
            return jmsTemplate.receive(queue);
        } finally {
            jmsTemplate.setReceiveTimeout(previous);
        }
    }

    /**
     * Checks that a queue stays empty for a short time.
     *
     * @param queue the name of the queue
     *
     * @return {@code true} when no message arrived
     */
    public boolean staysEmpty(String queue) {
        return receive(queue, ABSENCE_TIMEOUT) == null;
    }

    @Override
    public void close() throws Exception {
        broker.stop();
        broker.waitUntilStopped();
    }
}
