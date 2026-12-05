/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.security.token.validation.technical;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import eu.ecodex.connector.FileTestFixtures;
import eu.ecodex.connector.infrastructure.adapter.out.dss.ConnectorDssCertificateVerifier;
import eu.ecodex.connector.infrastructure.adapter.out.security.token.BaseTokenTest;
import eu.ecodex.connector.infrastructure.config.property.certificate.ConnectorCertificateVerifierProperties;
import eu.europa.esig.dss.model.InMemoryDocument;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@DisplayName("ConnectorTokenSignatureBasedTechnicalValidationGenerator reuse")
@SuppressWarnings({"MissingJavadocType", "MissingJavadocMethod"})
class ConnectorTokenSignatureBasedTechnicalValidationGeneratorReuseTest extends BaseTokenTest {
    @Autowired
    private ConnectorTokenSignatureBasedTechnicalValidationGenerator validationGenerator;
    @MockitoSpyBean
    private ConnectorDssCertificateVerifier certificateVerifier;

    @Test
    void should_build_the_certificate_verifier_once_for_several_documents() throws Exception {
        var document = new InMemoryDocument(
            FileTestFixtures.readAsBytes("raw/document/NonSigned.pdf"));

        validationGenerator.generate(document, null);
        validationGenerator.generate(document, null);
        validationGenerator.generate(document, null);

        verify(certificateVerifier, times(1)).createCommonCertificateVerifier(
            any(ConnectorCertificateVerifierProperties.class));
    }
}
