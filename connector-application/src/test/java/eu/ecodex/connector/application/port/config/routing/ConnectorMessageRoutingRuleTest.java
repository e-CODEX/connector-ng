/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.config.routing;

import static org.assertj.core.api.Assertions.assertThat;

import eu.ecodex.connector.domain.routing.ConnectorRoutingRulePattern;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("ConnectorMessageRoutingRule")
class ConnectorMessageRoutingRuleTest {
    private static ConnectorMessageRoutingRule rule(int priority) {
        return ConnectorMessageRoutingRule.builder()
                                          .linkName("link")
                                          .matchClause(new ConnectorRoutingRulePattern("equals(Action, 'a')"))
                                          .priority(priority)
                                          .build();
    }

    @Test
    void should_have_a_priority_of_zero_and_not_be_deleted_by_default() {
        var rule = ConnectorMessageRoutingRule.builder().linkName("link").build();

        assertThat(rule.getPriority()).isZero();
        assertThat(rule.isDeleted()).isFalse();
    }

    @Test
    void should_generate_an_identifier_of_eight_characters_by_default() {
        assertThat(rule(0).getRoutingRuleId()).hasSize(8);
    }

    @Test
    void should_generate_a_different_identifier_for_each_rule() {
        assertThat(rule(0).getRoutingRuleId()).isNotEqualTo(rule(0).getRoutingRuleId());
    }

    @Test
    void should_keep_the_identifier_it_is_given() {
        var rule = ConnectorMessageRoutingRule.builder().routingRuleId("fixed").build();

        assertThat(rule.getRoutingRuleId()).isEqualTo("fixed");
    }

    @Test
    void should_keep_the_priority_limits() {
        assertThat(-2000).isEqualTo(ConnectorMessageRoutingRule.HIGH_PRIORITY);
        assertThat(ConnectorMessageRoutingRule.LOW_PRIORITY).isEqualTo(2000);
    }

    @Test
    void should_sort_the_rules_from_the_highest_to_the_lowest_value() {
        var rules = new ArrayList<>(List.of(
            rule(-2000), rule(2000), rule(0), rule(5)
        ));

        rules.sort(ConnectorMessageRoutingRule.getComparator());

        assertThat(rules).extracting(ConnectorMessageRoutingRule::getPriority)
                         .containsExactly(2000, 5, 0, -2000);
    }
}
