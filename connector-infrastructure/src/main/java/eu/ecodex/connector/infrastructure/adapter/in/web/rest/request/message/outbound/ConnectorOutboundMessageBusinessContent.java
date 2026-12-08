/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.in.web.rest.request.message.outbound;

import eu.ecodex.connector.infrastructure.adapter.in.web.rest.validator.constraints.NotEmptyFile;
import jakarta.validation.Valid;
import java.io.Serializable;
import lombok.Builder;
import org.springframework.web.multipart.MultipartFile;

/**
 * Represents the business content of an outbound message: its XML content and, optionally, a
 * business document.
 *
 * @param xmlContent       the multipart file that represents the actual business content; must not
 *                         be null or empty
 * @param businessDocument the {@link ConnectorOutboundMessageBusinessDocument} containing metadata
 *                         and additional details regarding the business document; may be
 *                         {@code null}, in which case the XML content is the main document
 */
@Builder(toBuilder = true)
public record ConnectorOutboundMessageBusinessContent(
    @NotEmptyFile(message = "The [xmlContent] file must not be empty.")
    MultipartFile xmlContent,

    @Valid
    ConnectorOutboundMessageBusinessDocument businessDocument
) implements Serializable {
}
