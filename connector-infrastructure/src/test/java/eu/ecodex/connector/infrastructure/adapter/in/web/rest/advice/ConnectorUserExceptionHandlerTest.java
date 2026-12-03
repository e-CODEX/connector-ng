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

import eu.ecodex.connector.application.exception.user.ConnectorLastAdministratorException;
import eu.ecodex.connector.application.exception.user.ConnectorUserAlreadyExistsException;
import eu.ecodex.connector.application.exception.user.ConnectorUserBadCredentialsException;
import eu.ecodex.connector.application.exception.user.ConnectorUserIdentifierMismatchException;
import eu.ecodex.connector.application.exception.user.ConnectorUserInvalidPasswordException;
import eu.ecodex.connector.application.exception.user.ConnectorUserNotFoundException;
import eu.ecodex.connector.application.exception.user.ConnectorUserPasswordUpdateNotRequiredException;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice.user.ConnectorUserExceptionHandler;
import java.util.stream.Stream;
import org.junit.jupiter.params.provider.Arguments;
import org.springframework.http.HttpStatus;

/**
 * Unit tests for {@link ConnectorUserExceptionHandler}.
 */
class ConnectorUserExceptionHandlerTest extends AbstractExceptionHandlerTest {
    static Stream<Arguments> cases() {
        return Stream.of(
            mapped(new ConnectorUserPasswordUpdateNotRequiredException("not required"), HttpStatus.CONFLICT),
            mapped(new ConnectorUserInvalidPasswordException("invalid password"), HttpStatus.BAD_REQUEST),
            mapped(new ConnectorUserBadCredentialsException("bad credentials"), HttpStatus.UNAUTHORIZED),
            mapped(new ConnectorUserAlreadyExistsException("user exists"), HttpStatus.CONFLICT),
            mapped(new ConnectorUserNotFoundException("no user"), HttpStatus.NOT_FOUND),
            mapped(new ConnectorUserIdentifierMismatchException("mismatch"), HttpStatus.CONFLICT),
            mapped(new ConnectorLastAdministratorException("last administrator"), HttpStatus.CONFLICT)
        );
    }

    @Override
    protected Object handler() {
        return new ConnectorUserExceptionHandler();
    }
}
