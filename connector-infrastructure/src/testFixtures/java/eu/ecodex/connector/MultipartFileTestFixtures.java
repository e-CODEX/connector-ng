/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector;

import org.springframework.mock.web.MockMultipartFile;

/**
 * Builds the multipart files sent to the REST controllers in the tests.
 */
public final class MultipartFileTestFixtures {
    private MultipartFileTestFixtures() {
    }

    @SuppressWarnings("checkstyle:MissingJavadocMethod")
    public static MockMultipartFile createPart(
            String partName, String mediaType, String resourcePath, String filename) {
        return new MockMultipartFile(
                partName,
                filename,
                mediaType,
                FileTestFixtures.readAsBytes(resourcePath)
        );
    }
}
