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

import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentDeletedException;
import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentException;
import eu.ecodex.connector.application.exception.attachment.ConnectorMessageAttachmentNotFoundException;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice.attachment.ConnectorAttachmentExceptionHandler;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.exception.ConnectorAttachmentUploadException;
import java.util.stream.Stream;
import org.junit.jupiter.params.provider.Arguments;
import org.springframework.http.HttpStatus;

/**
 * Unit tests for {@link ConnectorAttachmentExceptionHandler}.
 */
class ConnectorAttachmentExceptionHandlerTest extends AbstractExceptionHandlerTest {
    static Stream<Arguments> cases() {
        return Stream.of(
            mapped(new ConnectorMessageAttachmentNotFoundException("attachment not found"), HttpStatus.NOT_FOUND),
            mapped(new ConnectorMessageAttachmentException("attachment conflict"), HttpStatus.CONFLICT),
            mapped(new ConnectorMessageAttachmentDeletedException("attachment deleted"), HttpStatus.CONFLICT),
            mapped(
                new ConnectorAttachmentUploadException("upload failed", new IllegalStateException()),
                HttpStatus.INTERNAL_SERVER_ERROR
            )
        );
    }

    @Override
    protected Object handler() {
        return new ConnectorAttachmentExceptionHandler();
    }
}
