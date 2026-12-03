/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.fixture;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.core.Ordered;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestContext;
import org.springframework.test.context.TestExecutionListener;
import org.springframework.util.StreamUtils;

/**
 * Fills the {@code transported_message} column of the transport steps loaded by the SQL fixtures.
 *
 * <p>The transported message is a large JSON document that would drift away from the domain
 * model if it were kept inside a SQL script. It lives in
 * {@code json/transport-step/<identifier>.json} instead, and this listener copies each file into
 * the row of the transport step with the same identifier. It runs right after the SQL scripts.
 *
 * <p>It is registered for every test through {@code META-INF/spring.factories}, and only acts on
 * the rows that still hold the {@code {}} placeholder of {@code message-transport-step.sql}.
 */
public class TransportedMessageFixtureListener implements TestExecutionListener, Ordered {
    private static final String LOCATION = "json/transport-step/%s.json";

    @Override
    public int getOrder() {
        // right after the SqlScriptsTestExecutionListener, which has the order 5000
        return 5100;
    }

    @Override
    public void beforeTestMethod(TestContext testContext) throws IOException {
        if (!testContext.hasApplicationContext()) {
            return;
        }
        var dataSource = testContext.getApplicationContext()
                                    .getBeanProvider(DataSource.class)
                                    .getIfAvailable();

        if (dataSource == null) {
            return;
        }

        var jdbcTemplate = new JdbcTemplate(dataSource);

        List<String> identifiers;

        try {
            identifiers = jdbcTemplate.queryForList(
                "SELECT identifier FROM connector_message_transport_steps "
                    + "WHERE transported_message = '{}'",
                String.class
            );
        } catch (DataAccessException e) {
            // the test does not use the connector schema
            return;
        }

        for (var identifier : identifiers) {
            var resource = new ClassPathResource(LOCATION.formatted(identifier));

            if (resource.exists()) {
                var json = StreamUtils.copyToString(
                    resource.getInputStream(),
                    StandardCharsets.UTF_8
                );
                jdbcTemplate.update(
                    "UPDATE connector_message_transport_steps SET transported_message = ? "
                        + "WHERE identifier = ?",
                    json, identifier
                );
            }
        }
    }
}
