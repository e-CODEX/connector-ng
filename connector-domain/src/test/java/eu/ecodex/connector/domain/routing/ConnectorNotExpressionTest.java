/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.domain.routing;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

import eu.ecodex.connector.message.BusinessMessageTestFixtures;
import eu.ecodex.connector.pmode.ActionTestFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for the {@code ConnectorNotExpression}.
 */
@DisplayName("ConnectorMessageRoutingNotExpression")
public class ConnectorNotExpressionTest {
    @Test
    void should_return_true_when_expression_matches() {
        var equalsExpression = new ConnectorEqualsExpression(TokenType.AS4_ACTION, "ConTest");
        var notExpression = new ConnectorNotExpression(equalsExpression, null);

        var evaluationResult = notExpression.evaluate(
            BusinessMessageTestFixtures.createOutboundMessage()
        );

        assertThat(evaluationResult).isTrue();
    }

    @Test
    void should_return_false_when_expression_does_not_match() {
        var equalsExpression = new ConnectorEqualsExpression(TokenType.AS4_ACTION, ActionTestFixtures.ACTION_NAME);
        var notExpression = new ConnectorNotExpression(equalsExpression, null);

        var evaluationResult = notExpression.evaluate(
            BusinessMessageTestFixtures.createOutboundMessage()
        );

        assertThat(evaluationResult).isFalse();
    }
}
