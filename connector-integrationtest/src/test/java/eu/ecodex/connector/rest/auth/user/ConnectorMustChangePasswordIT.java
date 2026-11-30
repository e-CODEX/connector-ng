/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest.auth.user;

import static org.assertj.core.api.Assertions.assertThat;

import eu.ecodex.connector.AbstractIntegrationTest;
import eu.ecodex.connector.domain.model.auth.ConnectorUserAuthenticationResult;
import eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.login.ConnectorLoginRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.RestTestClient;

class ConnectorMustChangePasswordIT extends AbstractIntegrationTest {
    @Autowired
    private RestTestClient apiClient;

    @AfterEach
    void cleanUp() {
        cleanDb();
    }

    @Test
    @Sql("classpath:sql/user.sql")
    void user_who_must_change_its_password_can_only_reach_the_password_endpoints() {
        var login = apiClient.post()
                             .uri("/api/v1/auth/login")
                             .contentType(MediaType.APPLICATION_JSON)
                             .body(ConnectorLoginRequest.builder()
                                                        .username("test-user3-it")
                                                        .password("Passw0rd123!")
                                                        .build())
                             .exchange()
                             .expectStatus()
                             .isOk()
                             .returnResult(ConnectorUserAuthenticationResult.class)
                             .getResponseBody();
        assertThat(login).isNotNull();
        var bearer = "Bearer " + login.accessToken();

        apiClient.get()
                 .uri("/api/v1/auth/me")
                 .header(HttpHeaders.AUTHORIZATION, bearer)
                 .exchange()
                 .expectStatus()
                 .isOk();

        apiClient.get()
                 .uri("/api/v1/link-partners")
                 .header(HttpHeaders.AUTHORIZATION, bearer)
                 .exchange()
                 .expectStatus()
                 .isForbidden();

        apiClient.get()
                 .uri("/api/v1/admin/users")
                 .header(HttpHeaders.AUTHORIZATION, bearer)
                 .exchange()
                 .expectStatus()
                 .isForbidden();
    }

    @Test
    @Sql("classpath:sql/user.sql")
    void user_who_has_no_pending_password_change_is_not_restricted() {
        apiClient.get()
                 .uri("/api/v1/link-partners")
                 .header(HttpHeaders.AUTHORIZATION, "Bearer " + generateDefaultAdminToken())
                 .exchange()
                 .expectStatus()
                 .isOk();
    }
}
