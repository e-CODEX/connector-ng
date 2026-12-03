/*
 * Copyright 2025 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.pmode;

import eu.ecodex.connector.domain.model.pmode.ConnectorProcessingModeAction;

/**
 * Builds the {@code ConnectorProcessingModeAction} used by the tests.
 */
public final class ActionTestFixtures {
    public static final String ACTION_NAME = "ConTest_Form";

    private ActionTestFixtures() {
    }

    public static ConnectorProcessingModeAction createAction() {
        return ConnectorProcessingModeAction.builder()
                                            .name(ACTION_NAME)
                                            .build();
    }
}
