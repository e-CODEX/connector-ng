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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Base class of the tests of the exception handlers.
 *
 * <p>The handler runs as the controller advice of a stub controller which throws the exception of
 * the test, so the tests do not start a Spring context. Each subclass lists the exceptions its
 * handler maps in a static {@code cases()} method, built with {@link #mapped}.
 */
abstract class AbstractExceptionHandlerTest {
    private final ThrowingController controller = new ThrowingController();
    private MockMvc mockMvc;

    /**
     * Describes an exception the handler maps to the status and the message of the exception.
     *
     * @param exception the exception the stub controller throws
     * @param status    the status the handler answers with
     *
     * @return the arguments of the test
     */
    protected static Arguments mapped(Exception exception, HttpStatus status) {
        return mapped(exception, status, exception.getMessage());
    }

    /**
     * Describes an exception the handler maps to a status and a message of its own.
     *
     * @param exception the exception the stub controller throws
     * @param status    the status the handler answers with
     * @param message   the message the handler answers with
     *
     * @return the arguments of the test
     */
    protected static Arguments mapped(Exception exception, HttpStatus status, String message) {
        return Arguments.of(exception.getClass().getSimpleName(), exception, status, message);
    }

    /**
     * Gives the handler under test.
     *
     * @return the controller advice to test
     */
    protected abstract Object handler();

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                                 .setControllerAdvice(handler())
                                 .build();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void should_map_the_exception_to_its_status_and_message(
        String name,
        Exception exception,
        HttpStatus status,
        String message) throws Exception {
        controller.throwing(exception);

        mockMvc.perform(get("/throw").accept(MediaType.APPLICATION_JSON))
               .andExpect(status().is(status.value()))
               .andExpect(jsonPath("$.status").value(status.value()))
               .andExpect(jsonPath("$.message").value(message));
    }

    /**
     * Stub controller which throws the exception it is given.
     */
    @RestController
    static class ThrowingController {
        private Exception exception;

        void throwing(Exception exception) {
            this.exception = exception;
        }

        @GetMapping("/throw")
        String throwIt() throws Exception {
            throw exception;
        }
    }
}
