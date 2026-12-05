/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.security.container;

import eu.ecodex.connector.infrastructure.adapter.out.security.util.ZipStreamUtil;
import java.util.Optional;
import org.springframework.util.StringUtils;

/**
 * The rules the name of a file of a container must follow, whether it is built or received.
 *
 * <p>The name of a file becomes the name of an attachment, and its storage identifier is the name
 * prefixed with a UUID. Both are limited to 255 characters, so a name which is too long, or which
 * the storage cannot keep, would make a message fail for ever when it is saved.
 */
public final class ConnectorContainerFileNames {
    /**
     * The identifier of an attachment is limited to 255 characters, and starts with a UUID (36
     * characters) and an underscore.
     */
    public static final int MAX_LENGTH = 255 - 37;

    private ConnectorContainerFileNames() {
    }

    /**
     * Tells what is wrong with a file name.
     *
     * @param name the name of a file of the container
     *
     * @return the description of the problem, which completes a sentence starting with "the name",
     *     or empty if the name can be used
     */
    public static Optional<String> violationOf(String name) {
        if (!StringUtils.hasText(name)) {
            return Optional.of("is blank");
        }

        if (name.length() > MAX_LENGTH) {
            return Optional.of("is longer than %d characters".formatted(MAX_LENGTH));
        }

        if (name.chars().anyMatch(Character::isISOControl)) {
            return Optional.of("contains a control character");
        }

        if (!ZipStreamUtil.isSafeEntryName(name)) {
            return Optional.of("is absolute or climbs out of the container");
        }

        return Optional.empty();
    }
}
