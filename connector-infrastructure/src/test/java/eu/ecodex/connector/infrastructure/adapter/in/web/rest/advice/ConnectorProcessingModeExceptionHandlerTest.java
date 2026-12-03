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

import eu.ecodex.connector.application.exception.pmode.ConnectorProcessingModeException;
import eu.ecodex.connector.application.exception.pmode.ConnectorProcessingModeNotFoundException;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice.pmode.ConnectorProcessingModeExceptionHandler;
import java.util.stream.Stream;
import org.junit.jupiter.params.provider.Arguments;
import org.springframework.http.HttpStatus;

/**
 * Unit tests for {@link ConnectorProcessingModeExceptionHandler}.
 */
class ConnectorProcessingModeExceptionHandlerTest extends AbstractExceptionHandlerTest {
    static Stream<Arguments> cases() {
        return Stream.of(
            mapped(new ConnectorProcessingModeNotFoundException("no pmode"), HttpStatus.NOT_FOUND),
            mapped(new ConnectorProcessingModeException("pmode conflict"), HttpStatus.CONFLICT)
        );
    }

    @Override
    protected Object handler() {
        return new ConnectorProcessingModeExceptionHandler();
    }
}
