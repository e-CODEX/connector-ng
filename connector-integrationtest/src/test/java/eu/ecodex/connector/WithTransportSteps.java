/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.test.context.jdbc.Sql;

/**
 * Test annotation that loads the message data (see {@link WithMessageData}) and the transport steps of the messages, with their statuses before a test.
 *
 * <p>The fixture groups of this package are not meant to be combined with each other, as the
 * larger ones already include the smaller ones. Only {@link WithUsers} can be added to any of
 * them.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Sql({
    "classpath:sql/business-domain.sql",
    "classpath:sql/processing-mode.sql",
    "classpath:sql/processing-mode-party.sql",
    "classpath:sql/processing-mode-service.sql",
    "classpath:sql/processing-mode-action.sql",
    "classpath:sql/message.sql",
    "classpath:sql/message-as4-properties.sql",
    "classpath:sql/attachment.sql",
    "classpath:sql/message-business-content.sql",
    "classpath:sql/message-business-document.sql",
    "classpath:sql/message-transport-step.sql",
    "classpath:sql/message-transport-step-statuses.sql"
})
public @interface WithTransportSteps {
}
