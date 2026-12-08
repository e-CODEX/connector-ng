/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.binding;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.ResolvableType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockMultipartHttpServletRequest;
import org.springframework.web.multipart.MultipartFile;

@DisplayName("MultipartAwareServletRequestDataBinder")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
class MultipartAwareServletRequestDataBinderTest {
    record Document(MultipartFile file, String type) {
    }

    record Content(MultipartFile xml, Document document) {
    }

    record Request(String id, Content content) {
    }

    private Request bind(MockMultipartHttpServletRequest request) {
        var binder = new MultipartAwareServletRequestDataBinder(null, "request");
        binder.setTargetType(ResolvableType.forClass(Request.class));
        binder.construct(request);

        return (Request) binder.getTarget();
    }

    private static MockMultipartHttpServletRequest request() {
        var request = new MockMultipartHttpServletRequest();
        request.setParameter("id", "message-1");

        return request;
    }

    @Test
    void should_build_a_nested_record_whose_values_are_only_files() {
        var request = request();
        request.addFile(new MockMultipartFile("content.xml", "xml.xml", "text/xml", "<a/>".getBytes()));

        var bound = bind(request);

        assertThat(bound.id()).isEqualTo("message-1");
        assertThat(bound.content()).isNotNull();
        assertThat(bound.content().xml().getOriginalFilename()).isEqualTo("xml.xml");
    }

    @Test
    void should_leave_a_nested_record_without_values_null() {
        var request = request();
        request.addFile(new MockMultipartFile("content.xml", "xml.xml", "text/xml", "<a/>".getBytes()));

        assertThat(bind(request).content().document()).isNull();
    }

    @Test
    void should_build_a_deeper_nested_record_whose_values_are_only_files() {
        var request = request();
        request.addFile(new MockMultipartFile("content.xml", "xml.xml", "text/xml", "<a/>".getBytes()));
        request.addFile(new MockMultipartFile(
            "content.document.file", "doc.pdf", "application/pdf", new byte[] {1}));

        var document = bind(request).content().document();

        assertThat(document).isNotNull();
        assertThat(document.file().getOriginalFilename()).isEqualTo("doc.pdf");
        assertThat(document.type()).isNull();
    }

    @Test
    void should_still_build_a_nested_record_with_plain_parameters() {
        var request = request();
        request.setParameter("content.document.type", "SIGNATURE_BASED");

        assertThat(bind(request).content().document().type()).isEqualTo("SIGNATURE_BASED");
    }
}
