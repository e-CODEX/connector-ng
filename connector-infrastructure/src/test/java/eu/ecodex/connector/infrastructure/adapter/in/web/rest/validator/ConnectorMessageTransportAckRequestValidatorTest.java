/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.validator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.transport.ConnectorMessageTransportAckRequest;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.transport.ConnectorMessageTransportSubmissionError;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.transport.ConnectorMessageTransportSubmissionStatus;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder;
import jakarta.validation.ConstraintValidatorContext.ConstraintViolationBuilder.NodeBuilderCustomizableContext;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Unit tests for {@link ConnectorMessageTransportAckRequestValidator}.
 */
@DisplayName("ConnectorMessageTransportAckRequestValidator")
public class ConnectorMessageTransportAckRequestValidatorTest {
    private static final ConnectorMessageTransportSubmissionError ERROR =
        new ConnectorMessageTransportSubmissionError("REJECTED", "unknown party", "backend");

    private final ConnectorMessageTransportAckRequestValidator validator =
        new ConnectorMessageTransportAckRequestValidator();
    private ConstraintValidatorContext context;
    private ConstraintViolationBuilder violationBuilder;

    @BeforeEach
    void setUp() {
        context = mock(ConstraintValidatorContext.class);
        violationBuilder = mock(ConstraintViolationBuilder.class);
        var nodeBuilder = mock(NodeBuilderCustomizableContext.class);
        when(context.buildConstraintViolationWithTemplate(anyString()))
            .thenReturn(violationBuilder);
        when(violationBuilder.addPropertyNode(anyString())).thenReturn(nodeBuilder);
    }

    @Test
    void should_leave_a_missing_request_or_status_to_not_null() {
        assertThat(validator.isValid(null, context)).isTrue();
        assertThat(validator.isValid(request(null, "id", List.of()), context)).isTrue();
        verify(context, never()).disableDefaultConstraintViolation();
    }

    @Nested
    @DisplayName("when the status is SUCCESS")
    class WhenTheStatusIsSuccess {
        @Test
        void should_accept_an_identifier_without_errors() {
            assertThat(validator.isValid(success("backend-1", null), context)).isTrue();
            assertThat(validator.isValid(success("backend-1", List.of()), context)).isTrue();
        }

        @ParameterizedTest
        @ValueSource(strings = {"", " ", "\t"})
        void should_refuse_a_blank_identifier(String identifier) {
            assertThat(validator.isValid(success(identifier, null), context)).isFalse();

            verify(violationBuilder).addPropertyNode("assignedBackendMessageIdentifier");
        }

        @Test
        void should_refuse_a_missing_identifier() {
            assertThat(validator.isValid(success(null, null), context)).isFalse();

            verify(violationBuilder).addPropertyNode("assignedBackendMessageIdentifier");
        }

        @Test
        void should_refuse_errors() {
            assertThat(validator.isValid(success("backend-1", List.of(ERROR)), context))
                .isFalse();

            verify(violationBuilder).addPropertyNode("errors");
        }

        @Test
        void should_report_every_violation() {
            assertThat(validator.isValid(success(null, List.of(ERROR)), context)).isFalse();

            verify(violationBuilder).addPropertyNode("assignedBackendMessageIdentifier");
            verify(violationBuilder).addPropertyNode("errors");
        }
    }

    @Nested
    @DisplayName("when the status is FAILURE")
    class WhenTheStatusIsFailure {
        @Test
        void should_accept_errors() {
            assertThat(validator.isValid(failure(List.of(ERROR)), context)).isTrue();
            verify(context, never()).buildConstraintViolationWithTemplate(anyString());
        }

        @Test
        void should_accept_an_identifier_given_with_the_errors() {
            var request = request(
                ConnectorMessageTransportSubmissionStatus.FAILURE, "backend-1", List.of(ERROR)
            );

            assertThat(validator.isValid(request, context)).isTrue();
        }

        @Test
        void should_refuse_missing_or_empty_errors() {
            assertThat(validator.isValid(failure(null), context)).isFalse();
            assertThat(validator.isValid(failure(List.of()), context)).isFalse();

            verify(violationBuilder, times(2)).addPropertyNode("errors");
        }
    }

    private static ConnectorMessageTransportAckRequest success(
        String identifier,
        List<ConnectorMessageTransportSubmissionError> errors) {
        return request(ConnectorMessageTransportSubmissionStatus.SUCCESS, identifier, errors);
    }

    private static ConnectorMessageTransportAckRequest failure(
        List<ConnectorMessageTransportSubmissionError> errors) {
        return request(ConnectorMessageTransportSubmissionStatus.FAILURE, null, errors);
    }

    private static ConnectorMessageTransportAckRequest request(
        ConnectorMessageTransportSubmissionStatus status,
        String identifier,
        List<ConnectorMessageTransportSubmissionError> errors) {
        return new ConnectorMessageTransportAckRequest(status, identifier, errors);
    }
}
