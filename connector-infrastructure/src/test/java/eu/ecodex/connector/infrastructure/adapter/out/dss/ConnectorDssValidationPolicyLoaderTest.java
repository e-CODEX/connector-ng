/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.dss;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;

@DisplayName("ConnectorDssValidationPolicyLoader")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
class ConnectorDssValidationPolicyLoaderTest {
    private final ConnectorDssValidationPolicyLoader loader =
        new ConnectorDssValidationPolicyLoader();

    @Test
    void should_use_the_default_policy_when_no_constraints_are_given() {
        assertThat(loader.load(null)).isNull();
    }

    @Test
    void should_load_the_constraints() {
        assertThat(loader.load(new ClassPathResource("102853/constraint.xml"))).isNotNull();
    }

    @Test
    void should_parse_the_constraints_once() {
        var first = loader.load(new ClassPathResource("102853/constraint.xml"));
        var second = loader.load(new ClassPathResource("102853/constraint.xml"));

        assertThat(second).isSameAs(first);
    }

    @Test
    void should_open_the_resource_only_once() throws IOException {
        var resource = mock(Resource.class);
        when(resource.getDescription()).thenReturn("policy");
        when(resource.getInputStream()).thenAnswer(
            invocation -> new ClassPathResource("102853/constraint.xml").getInputStream());

        loader.load(resource);
        loader.load(resource);

        verify(resource, times(1)).getInputStream();
    }

    @Test
    void should_close_the_stream_it_opened() throws IOException {
        var closed = new boolean[1];
        var resource = mock(Resource.class);
        when(resource.getDescription()).thenReturn("policy");
        when(resource.getInputStream()).thenReturn(new InputStream() {
            private final InputStream delegate =
                new ClassPathResource("102853/constraint.xml").getInputStream();

            @Override
            public int read() throws IOException {
                return delegate.read();
            }

            @Override
            public int read(byte[] buffer, int offset, int length) throws IOException {
                return delegate.read(buffer, offset, length);
            }

            @Override
            public void close() throws IOException {
                closed[0] = true;
                delegate.close();
            }
        });

        loader.load(resource);

        assertThat(closed[0]).isTrue();
    }

    @Test
    void should_load_each_resource_on_its_own() {
        var first = loader.load(new ClassPathResource("102853/constraint.xml"));
        var second = loader.load(new ClassPathResource("102853/constraint.xml"));
        var other = new ByteArrayResource("<other/>".getBytes());

        assertThat(second).isSameAs(first);
        assertThatThrownBy(() -> loader.load(other)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void should_refuse_a_resource_which_cannot_be_read() {
        assertThatThrownBy(() -> loader.load(new ClassPathResource("missing/constraint.xml")))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Cannot open signature validation constraints")
            .hasMessageContaining("missing/constraint.xml");
    }

    @Test
    void should_refuse_content_which_is_not_a_policy() {
        var notAPolicy = new ByteArrayResource("not xml".getBytes());

        assertThatThrownBy(() -> loader.load(notAPolicy))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Cannot open signature validation constraints");
    }
}
