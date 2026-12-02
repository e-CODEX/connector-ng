/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.validator.constraints;

import eu.ecodex.connector.infrastructure.adapter.in.web.rest.validator.ConnectorMessageTransportAckRequestValidator;
import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Checks that the content of an acknowledgement of a transport step matches its status: a
 * {@code SUCCESS} gives the identifier assigned by the backend and no errors, a {@code FAILURE}
 * gives at least one error.
 *
 * @see ConnectorMessageTransportAckRequestValidator
 */
@Documented
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ConnectorMessageTransportAckRequestValidator.class)
public @interface ValidConnectorMessageTransportAckRequest {
    /**
     * The message reported when the acknowledgement is not valid.
     *
     * @return the violation message
     */
    String message() default "Invalid connector message transport ack request";

    /**
     * The validation groups the constraint belongs to.
     *
     * @return the validation groups
     */
    Class<?>[] groups() default {};

    /**
     * The payload clients can attach to the constraint.
     *
     * @return the payload types
     */
    Class<? extends Payload>[] payload() default {};
}
