/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;


class RestClientConfigTest {
    private HttpServer server;

    private static void respond(HttpExchange exchange, int status) throws IOException {
        exchange.sendResponseHeaders(status, -1);
        exchange.close();
    }

    private String url(String path) {
        return "http://127.0.0.1:" + server.getAddress().getPort() + path;
    }

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/slow", exchange -> {
            try {
                Thread.sleep(15_500);  // longer than the 15s read timeout used
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            respond(exchange, 200);
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private ApplicationContextRunner runner() {
        return new ApplicationContextRunner()
            .withUserConfiguration(RestClientConfig.class)
            .withBean(RestClient.Builder.class, RestClient::builder);
    }

    @Test
    void registers_the_backend_delivery_client() {
        runner()
            .run(context -> {
                assertThat(context).hasBean("backendDeliveryRestClient");
                assertThat(context.getBean("backendDeliveryRestClient"))
                    .isInstanceOf(RestClient.class);
            });
    }

    @Test
    void fails_when_the_backend_answers_slower_than_the_read_timeout() {
        runner().withPropertyValues("connector.backend.delivery.read-timeout=200ms").run(
            context -> {
                var client = context.getBean("backendDeliveryRestClient", RestClient.class);
                assertThatThrownBy(
                    () -> client.get().uri(url("/slow")).retrieve().toBodilessEntity())
                    .isInstanceOf(ResourceAccessException.class);
            });
    }
}