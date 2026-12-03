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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eu.ecodex.connector.infrastructure.adapter.in.web.rest.exception.ConnectorBadRequestException;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.exception.ConnectorInternalServerException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.provider.Arguments;
import org.springframework.beans.NullValueInNestedPathException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Unit tests for {@link GlobalExceptionHandler}.
 */
class GlobalExceptionHandlerTest extends AbstractExceptionHandlerTest {
    static Stream<Arguments> cases() {
        return Stream.of(
            mapped(new ConnectorBadRequestException("bad request"), HttpStatus.BAD_REQUEST),
            mapped(
                new ConnectorInternalServerException("internal error", new IllegalStateException()),
                HttpStatus.INTERNAL_SERVER_ERROR
            ),
            mapped(
                new NullValueInNestedPathException(Object.class, "party"),
                HttpStatus.BAD_REQUEST,
                "The [party] is malformed or incomplete"
            )
        );
    }

    @Override
    protected Object handler() {
        return new GlobalExceptionHandler();
    }

    @Nested
    @DisplayName("when a request cannot be bound")
    class WhenARequestCannotBeBound {
        private final MockMvc mockMvc = MockMvcBuilders
            .standaloneSetup(new BindingController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

        @Test
        void should_list_the_values_of_an_enum_parameter_which_is_invalid() throws Exception {
            mockMvc.perform(get("/enum").param("kind", "UNKNOWN"))
                   .andExpect(status().isBadRequest())
                   .andExpect(jsonPath("$.status").value(400))
                   .andExpect(jsonPath("$.message").value("kind must be one of: [FIRST, SECOND]"));
        }

        @Test
        void should_report_a_parameter_which_is_not_an_enum_without_its_value() throws Exception {
            mockMvc.perform(get("/number").param("count", "abc"))
                   .andExpect(status().isBadRequest())
                   .andExpect(jsonPath("$.message").value("Parameter 'count' has an invalid value"));
        }

        @Test
        void should_list_the_values_of_an_enum_field_of_the_body_which_is_invalid()
            throws Exception {
            mockMvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON)
                                         .content("{\"kind\": \"UNKNOWN\", \"name\": \"n\"}"))
                   .andExpect(status().isBadRequest())
                   .andExpect(jsonPath("$.message").value("kind must be one of [FIRST, SECOND]"));
        }

        @Test
        void should_answer_a_generic_message_for_a_body_which_is_not_json() throws Exception {
            mockMvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON)
                                         .content("not json"))
                   .andExpect(status().isBadRequest())
                   .andExpect(jsonPath("$.message").value("Malformed request body"));
        }

        @Test
        void should_join_the_messages_of_the_constraints_the_body_breaks() throws Exception {
            mockMvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON)
                                         .content("{\"kind\": \"FIRST\", \"name\": \" \"}"))
                   .andExpect(status().isBadRequest())
                   .andExpect(jsonPath("$.message").value("name is required"));
        }
    }

    enum Kind {
        FIRST,
        SECOND
    }

    record Body(Kind kind, @NotBlank(message = "name is required") String name) {
    }

    @RestController
    static class BindingController {
        @GetMapping("/enum")
        String enumParameter(@RequestParam Kind kind) {
            return kind.name();
        }

        @GetMapping("/number")
        String numberParameter(@RequestParam int count) {
            return String.valueOf(count);
        }

        @PostMapping("/body")
        String body(@Valid @RequestBody Body body) {
            return body.name();
        }
    }
}
