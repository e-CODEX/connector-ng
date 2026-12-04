/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.security.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import eu.ecodex.connector.infrastructure.adapter.out.security.model.token.ConnectorToken;
import eu.ecodex.connector.infrastructure.adapter.out.security.model.token.ConnectorTokenDocument;
import eu.europa.esig.dss.model.InMemoryDocument;
import jakarta.xml.bind.JAXBException;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

@DisplayName("XMLStreamUtil")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
class XMLStreamUtilTest {
    private static ByteArrayInputStream stream(String xml) {
        return new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8));
    }

    private static ConnectorToken token() {
        var document = new ConnectorTokenDocument();
        document.setFilename("business.pdf");
        var token = new ConnectorToken();
        token.setDocument(document);
        return token;
    }

    @Test
    void should_decode_the_token_it_encoded() throws Exception {
        var encoded = XMLStreamUtil.encodeXMLStream(token());

        var decoded = XMLStreamUtil.decodeXMLStream(new ByteArrayInputStream(
            encoded.toByteArray()
        ));

        assertThat(decoded.getDocument().getFilename()).isEqualTo("business.pdf");
    }

    @Test
    void should_refuse_a_document_type_declaration(@TempDir Path directory) throws Exception {
        var secret = Files.writeString(directory.resolve("secret.txt"), "top-secret");
        var xml = "<?xml version=\"1.0\"?>"
            + "<!DOCTYPE token [<!ENTITY xxe SYSTEM \"" + secret.toUri() + "\">]>"
            + "<token>&xxe;</token>";

        assertThatThrownBy(() -> XMLStreamUtil.decodeXMLStream(stream(xml)))
            .isInstanceOf(JAXBException.class)
            .hasStackTraceContaining("DOCTYPE");
    }

    @Test
    void should_refuse_an_entity_expansion_bomb() {
        var xml = "<?xml version=\"1.0\"?>"
            + "<!DOCTYPE lolz [<!ENTITY a \"aaaaaaaaaa\"><!ENTITY b \"&a;&a;&a;&a;&a;\">]>"
            + "<lolz>&b;</lolz>";

        assertThatThrownBy(() -> XMLStreamUtil.decodeXMLStream(stream(xml)))
            .isInstanceOf(JAXBException.class);
    }

    @Test
    void should_refuse_an_xml_which_is_not_a_token() {
        assertThatThrownBy(() -> XMLStreamUtil.decodeXMLStream(stream("<other/>")))
            .isInstanceOf(Exception.class);
    }

    @Test
    void should_recognise_a_well_formed_xml_file() {
        var document = new InMemoryDocument(
            "<a><b/></a>".getBytes(StandardCharsets.UTF_8), "token.xml"
        );

        assertThat(XMLStreamUtil.isXmlFile(document)).isTrue();
    }

    @Test
    void should_not_recognise_a_malformed_file() {
        var document = new InMemoryDocument(
            "<a><b></a>".getBytes(StandardCharsets.UTF_8), "token.xml"
        );

        assertThat(XMLStreamUtil.isXmlFile(document)).isFalse();
    }

    @Test
    void should_not_recognise_an_xml_file_with_a_document_type() {
        var document = new InMemoryDocument(
            "<!DOCTYPE a [<!ENTITY x \"y\">]><a>&x;</a>".getBytes(StandardCharsets.UTF_8),
            "token.xml"
        );

        assertThat(XMLStreamUtil.isXmlFile(document)).isFalse();
    }
}
