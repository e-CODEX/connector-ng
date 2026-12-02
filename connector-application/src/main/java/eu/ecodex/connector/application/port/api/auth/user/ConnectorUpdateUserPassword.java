/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.api.auth.user;

import eu.ecodex.connector.application.exception.user.ConnectorUserBadCredentialsException;
import eu.ecodex.connector.application.exception.user.ConnectorUserInvalidPasswordException;
import eu.ecodex.connector.application.exception.user.ConnectorUserNotFoundException;
import eu.ecodex.connector.domain.model.user.ConnectorUser;
import jakarta.annotation.Nonnull;


/**
 * Use case for changing the password of an existing user of the connector system.
 */
public interface ConnectorUpdateUserPassword {
    /**
     * Updates the password of an existing {@link ConnectorUser} with the data provided in the given
     * command.
     *
     * @param passwordUpdateData the {@link ConnectorUpdateUserPasswordCommand} carrying the data
     *                           used to update the user's password after login (must not be null)
     *
     * @throws ConnectorUserNotFoundException        if no user matches the user identifier carried
     *                                               by the command
     * @throws ConnectorUserBadCredentialsException  if the access token does not match the user
     * @throws ConnectorUserInvalidPasswordException if the current password is incorrect, or if the
     *                                               new password is the same as the current one
     */
    void execute(@Nonnull ConnectorUpdateUserPasswordCommand passwordUpdateData);
}
