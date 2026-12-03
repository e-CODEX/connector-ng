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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.ecodex.connector.application.exception.NotFoundException;
import eu.ecodex.connector.application.exception.pmode.ConnectorProcessingModeActionNotFoundException;
import eu.ecodex.connector.application.exception.pmode.ConnectorProcessingModeServiceNotFoundException;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice.attachment.ConnectorAttachmentExceptionHandler;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice.message.ConnectorMessageExceptionHandler;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice.pmode.ConnectorProcessingModeExceptionHandler;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice.queue.ConnectorQueueExceptionHandler;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice.role.ConnectorUserRoleExceptionHandler;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.advice.user.ConnectorUserExceptionHandler;
import java.lang.reflect.Constructor;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Checks that every {@link NotFoundException} of the application is answered with {@code 404} by
 * one of the exception handlers.
 *
 * <p>The exceptions are found on the class path, so a new subclass without a handler makes the
 * test fail.
 */
class NotFoundExceptionsMappingTest {
    /**
     * The exceptions a REST request cannot end with: the business message verifier throws them
     * and catches them itself.
     */
    private static final Set<Class<?>> NEVER_REACH_THE_API = Set.of(
        ConnectorProcessingModeServiceNotFoundException.class,
        ConnectorProcessingModeActionNotFoundException.class
    );

    private final ThrowingController controller = new ThrowingController();
    private MockMvc mockMvc;

    static Stream<Class<?>> notFoundExceptions() {
        var scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AssignableTypeFilter(NotFoundException.class));

        return scanner.findCandidateComponents("eu.ecodex.connector.application.exception")
                      .stream()
                      .map(BeanDefinition::getBeanClassName)
                      .map(NotFoundExceptionsMappingTest::load)
                      .filter(type -> !NEVER_REACH_THE_API.contains(type))
                      .sorted((a, b) -> a.getSimpleName().compareTo(b.getSimpleName()));
    }

    private static Class<?> load(String className) {
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
            .standaloneSetup(controller)
            .setControllerAdvice(
                new GlobalExceptionHandler(),
                new ConnectorAttachmentExceptionHandler(),
                new ConnectorMessageExceptionHandler(),
                new ConnectorProcessingModeExceptionHandler(),
                new ConnectorQueueExceptionHandler(),
                new ConnectorUserRoleExceptionHandler(),
                new ConnectorUserExceptionHandler()
            )
            .build();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("notFoundExceptions")
    void should_be_answered_with_404(Class<?> type) throws Exception {
        controller.throwing(instanceOf(type));

        mockMvc.perform(get("/throw")).andExpect(status().isNotFound());
    }

    private static Exception instanceOf(Class<?> type) throws Exception {
        // the constructors only take strings: a message, or a queue name and a message identifier
        Constructor<?> constructor = Arrays.stream(type.getConstructors())
                                           .filter(c -> Arrays.stream(c.getParameterTypes())
                                                              .allMatch(String.class::equals))
                                           .findFirst()
                                           .orElseThrow();
        var arguments = new Object[constructor.getParameterCount()];
        Arrays.fill(arguments, "value");

        return (Exception) constructor.newInstance(arguments);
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
