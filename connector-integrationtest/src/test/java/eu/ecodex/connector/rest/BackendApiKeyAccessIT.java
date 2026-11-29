/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.rest;

import eu.ecodex.connector.AbstractIntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.client.RestTestClient;

@DisplayName("BackendApiKeyAccessIT REST")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
public class BackendApiKeyAccessIT extends AbstractIntegrationTest {
    @Autowired
    private RestTestClient apiClient;

    @AfterEach
    void cleanUp() {
        cleanDb();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/v1/attachments/upload",
        "/api/v1/messages/outbound",
        "/api/v1/messages/evidence-trigger"
    })
    void should_answer_401_without_api_key(String path) {
        apiClient.post()
                 .uri(path)
                 .contentType(MediaType.APPLICATION_JSON)
                 .exchange()
                 .expectStatus().isUnauthorized();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/api/v1/attachments/upload",
        "/api/v1/messages/outbound",
        "/api/v1/messages/evidence-trigger",
        "/api/v1/link-partners"
    })
    void should_answer_401_with_an_unknown_api_key(String path) {
        apiClient.post()
                 .uri(path)
                 .header(API_KEY_HEADER, "not-the-key")
                 .contentType(MediaType.APPLICATION_JSON)
                 .exchange()
                 .expectStatus().isUnauthorized();
    }

    @ParameterizedTest
    @Sql({"classpath:sql/user.sql"})
    @ValueSource(strings = {
        "/api/v1/messages/outbound",
        "/api/v1/messages/evidence-trigger"
    })
    void should_answer_403_to_an_administrator_calling_a_backend_endpoint(String path) {
        apiClient.post()
                 .uri(path)
                 .header(HttpHeaders.AUTHORIZATION, "Bearer " + generateDefaultAdminToken())
                 .contentType(MediaType.APPLICATION_JSON)
                 .exchange()
                 .expectStatus().isForbidden();
    }

    @Test
    void should_answer_401_to_the_reference_data_without_api_key() {
        apiClient.get().uri("/api/v1/link-partners").exchange().expectStatus().isUnauthorized();
    }

    @Test
    @Sql({"classpath:sql/user.sql"})
    void should_open_the_reference_data_to_an_administrator() {
        apiClient.get()
                 .uri("/api/v1/link-partners")
                 .header(HttpHeaders.AUTHORIZATION, "Bearer " + generateDefaultAdminToken())
                 .exchange()
                 .expectStatus().isOk();
    }

    @Test
    void should_not_accept_the_api_key_on_the_administration_api() {
        apiClient.get()
                 .uri("/api/v1/admin/users")
                 .header(API_KEY_HEADER, API_KEY)
                 .exchange()
                 .expectStatus().isUnauthorized();
    }

    @Test
    void should_accept_the_api_key_of_a_backend() {
        apiClient.post()
                 .uri("/api/v1/attachments/upload")
                 .header(API_KEY_HEADER, API_KEY)
                 .contentType(MediaType.MULTIPART_FORM_DATA)
                 .body(produceAttachmentPart(1))
                 .exchange()
                 .expectStatus().isCreated();
    }

    @Test
    @Sql({"classpath:sql/user.sql"})
    void should_let_an_administrator_upload_an_attachment() {
        apiClient.post()
                 .uri("/api/v1/attachments/upload")
                 .header(HttpHeaders.AUTHORIZATION, "Bearer " + generateDefaultAdminToken())
                 .contentType(MediaType.MULTIPART_FORM_DATA)
                 .body(produceAttachmentPart(1))
                 .exchange()
                 .expectStatus().isCreated();
    }

    @Test
    @Sql({"classpath:sql/user.sql"})
    void should_answer_403_to_a_user_without_the_admin_role_uploading_an_attachment() {
        apiClient.post()
                 .uri("/api/v1/attachments/upload")
                 .header(HttpHeaders.AUTHORIZATION, "Bearer " + generateDefaultSimpleUserToken())
                 .contentType(MediaType.MULTIPART_FORM_DATA)
                 .body(produceAttachmentPart(1))
                 .exchange()
                 .expectStatus().isForbidden();
    }
}
