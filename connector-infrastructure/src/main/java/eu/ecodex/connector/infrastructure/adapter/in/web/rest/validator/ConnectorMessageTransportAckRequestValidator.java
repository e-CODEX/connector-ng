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

import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.transport.ConnectorMessageTransportAckRequest;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.transport.ConnectorMessageTransportSubmissionStatus;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.validator.constraints.ValidConnectorMessageTransportAckRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.springframework.util.StringUtils;

/**
 * Validates a {@link ConnectorMessageTransportAckRequest}.
 *
 * <p>A {@code SUCCESS} needs the identifier assigned by the backend (not blank) and no errors. A
 * {@code FAILURE} needs at least one error. A missing request or status is valid here: it is
 * refused by {@code @NotNull} on the status. Each violation is reported on the property at fault.
 */
public class ConnectorMessageTransportAckRequestValidator
    implements ConstraintValidator<
    ValidConnectorMessageTransportAckRequest,
    ConnectorMessageTransportAckRequest> {
    private static final String IDENTIFIER_PROPERTY = "assignedBackendMessageIdentifier";
    private static final String ERRORS_PROPERTY = "errors";

    private static void addViolation(
        ConstraintValidatorContext context,
        String property,
        String message) {
        context.buildConstraintViolationWithTemplate(message)
               .addPropertyNode(property)
               .addConstraintViolation();
    }

    /**
     * Checks the content of the acknowledgement against its status.
     *
     * @param request the acknowledgement to check
     * @param context the context used to report the violations
     *
     * @return {@code true} if the acknowledgement is valid
     */
    @Override
    public boolean isValid(
        ConnectorMessageTransportAckRequest request,
        ConstraintValidatorContext context) {
        if (request == null || request.status() == null) {
            return true;
        }

        context.disableDefaultConstraintViolation();

        return request.status() == ConnectorMessageTransportSubmissionStatus.SUCCESS
            ? isValidSuccess(request, context)
            : isValidFailure(request, context);
    }

    private boolean isValidSuccess(
        ConnectorMessageTransportAckRequest request,
        ConstraintValidatorContext context) {
        var valid = true;

        if (!StringUtils.hasText(request.assignedBackendMessageIdentifier())) {
            addViolation(
                context, IDENTIFIER_PROPERTY, "must not be blank when status is SUCCESS"
            );
            valid = false;
        }

        if (hasErrors(request)) {
            addViolation(context, ERRORS_PROPERTY, "must be empty when status is SUCCESS");
            valid = false;
        }

        return valid;
    }

    private boolean isValidFailure(
        ConnectorMessageTransportAckRequest request,
        ConstraintValidatorContext context) {
        if (hasErrors(request)) {
            return true;
        }

        addViolation(context, ERRORS_PROPERTY, "must not be empty when status is FAILURE");

        return false;
    }

    private boolean hasErrors(ConnectorMessageTransportAckRequest request) {
        return request.errors() != null && !request.errors().isEmpty();
    }
}
