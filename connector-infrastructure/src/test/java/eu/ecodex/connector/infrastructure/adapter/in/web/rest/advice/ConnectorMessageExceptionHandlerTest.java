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

import eu.ecodex.connector.application.exception.businessdomain.ConnectorBusinessDomainAlreadyExistsException;
import eu.ecodex.connector.application.exception.businessdomain.ConnectorBusinessDomainNotFoundException;
import eu.ecodex.connector.application.exception.c2ctest.ConnectorC2CTestMessageDisabledException;
import eu.ecodex.connector.application.exception.evidence.ConnectorEvidenceException;
import eu.ecodex.connector.application.exception.evidence.ConnectorEvidenceNotFoundException;
import eu.ecodex.connector.application.exception.message.ConnectorLinkPartnerNotOwnerException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageNotFoundException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageTransportStepAnswerException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageTransportStepNotFoundException;
import eu.ecodex.connector.application.exception.message.ConnectorMessageTransportStepRetryException;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice.message.ConnectorMessageExceptionHandler;
import java.util.stream.Stream;
import org.junit.jupiter.params.provider.Arguments;
import org.springframework.http.HttpStatus;

/**
 * Unit tests for {@link ConnectorMessageExceptionHandler}.
 */
class ConnectorMessageExceptionHandlerTest extends AbstractExceptionHandlerTest {
    static Stream<Arguments> cases() {
        return Stream.of(
            mapped(new ConnectorBusinessDomainAlreadyExistsException("domain exists"), HttpStatus.CONFLICT),
            mapped(new ConnectorC2CTestMessageDisabledException("test message disabled"), HttpStatus.CONFLICT),
            mapped(new ConnectorBusinessDomainNotFoundException("no domain"), HttpStatus.NOT_FOUND),
            mapped(new ConnectorMessageNotFoundException("no message"), HttpStatus.NOT_FOUND),
            mapped(new ConnectorMessageTransportStepNotFoundException("no step"), HttpStatus.NOT_FOUND),
            mapped(new ConnectorMessageTransportStepAnswerException("invalid answer"), HttpStatus.BAD_REQUEST),
            mapped(new ConnectorMessageTransportStepRetryException("cannot retry"), HttpStatus.CONFLICT),
            mapped(new ConnectorEvidenceNotFoundException("no evidence"), HttpStatus.NOT_FOUND),
            mapped(new ConnectorEvidenceException("evidence conflict"), HttpStatus.CONFLICT),
            // the step of another backend is reported as not found, without naming the owner
            mapped(
                new ConnectorLinkPartnerNotOwnerException("belongs to backend_bob"),
                HttpStatus.NOT_FOUND,
                "Transport step not found"
            )
        );
    }

    @Override
    protected Object handler() {
        return new ConnectorMessageExceptionHandler();
    }
}
