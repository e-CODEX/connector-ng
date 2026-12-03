/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice;

import eu.ecodex.connector.application.exception.queue.ConnectorQueueDlqNotSupportedException;
import eu.ecodex.connector.application.exception.queue.ConnectorQueueMessageDeleteException;
import eu.ecodex.connector.application.exception.queue.ConnectorQueueMessageNotFoundException;
import eu.ecodex.connector.application.exception.queue.ConnectorQueueMessageReplayException;
import eu.ecodex.connector.application.exception.queue.ConnectorQueueNotFoundException;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice.queue.ConnectorQueueExceptionHandler;
import java.util.stream.Stream;
import org.junit.jupiter.params.provider.Arguments;
import org.springframework.http.HttpStatus;

/**
 * Unit tests for {@link ConnectorQueueExceptionHandler}.
 */
class ConnectorQueueExceptionHandlerTest extends AbstractExceptionHandlerTest {
    static Stream<Arguments> cases() {
        return Stream.of(
            mapped(new ConnectorQueueDlqNotSupportedException("queue"), HttpStatus.BAD_REQUEST),
            mapped(new ConnectorQueueNotFoundException("queue"), HttpStatus.NOT_FOUND),
            mapped(new ConnectorQueueMessageNotFoundException("queue", "message-1"), HttpStatus.NOT_FOUND),
            mapped(new ConnectorQueueMessageReplayException("queue", "message-1"), HttpStatus.CONFLICT),
            mapped(
                new ConnectorQueueMessageDeleteException(
                    "queue", "message-1", new IllegalStateException()
                ),
                HttpStatus.CONFLICT
            )
        );
    }

    @Override
    protected Object handler() {
        return new ConnectorQueueExceptionHandler();
    }
}
