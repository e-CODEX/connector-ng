/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.port.spi.auth.user;

import eu.ecodex.connector.application.exception.role.ConnectorRoleNotFoundException;
import eu.ecodex.connector.domain.model.user.ConnectorUser;
import jakarta.annotation.Nonnull;
import java.util.List;
import java.util.Optional;

/**
 * Repository (port) for persisting and querying {@link ConnectorUser} objects.
 */
public interface ConnectorUserRepository {
    /**
     * Persists a ConnectorUser entity in the persistence layer. The method saves the provided
     * ConnectorUser object and returns the saved instance, which may contain modifications such as
     * assigned identifiers or updated timestamps.
     *
     * @param user the ConnectorUser entity to be saved; must not be null
     *
     * @return the saved ConnectorUser entity
     *
     * @throws ConnectorRoleNotFoundException if a role of the user does not exist
     */
    ConnectorUser save(@Nonnull ConnectorUser user);

    /**
     * Retrieves a {@code ConnectorUser} entity by its UUID.
     *
     * <p>This method queries the persistence layer to find and return a {@code ConnectorUser}
     * wrapped in an {@code Optional}. If no user with the given UUID is found, the method returns
     * an empty {@code Optional}.
     *
     * @param identifier the UUID of the {@code ConnectorUser} to retrieve; must not be null
     *
     * @return an {@code Optional} containing the {@code ConnectorUser} if found, or an empty
     *     {@code Optional} if no user exists with the given UUID
     */
    Optional<ConnectorUser> findByUuid(@Nonnull String identifier);

    /**
     * Retrieves a ConnectorUser entity based on the provided username.
     *
     * <p>This method queries the persistence layer to find and return a ConnectorUser
     * wrapped in an Optional. If no user with the given username is found, the method returns an
     * empty Optional.
     *
     * @param username the username of the ConnectorUser to retrieve; must not be null
     *
     * @return an Optional containing the ConnectorUser if found, or an empty Optional if no user
     *     exists with the given username
     */
    Optional<ConnectorUser> findByUsername(@Nonnull String username);

    /**
     * Retrieves an active ConnectorUser entity based on the provided username.
     *
     * <p>This method queries the persistence layer to find and return a ConnectorUser
     * wrapped in an Optional. If no user with the given username is found, the method returns an
     * empty Optional.
     *
     * @param username the username of the ConnectorUser to retrieve; must not be null
     * @param active   whether the user must be active
     *
     * @return an Optional containing the ConnectorUser if found, or an empty Optional if no user
     *     exists with the given username
     */
    Optional<ConnectorUser> findByUsernameAndActive(@Nonnull String username, boolean active);

    /**
     * Retrieves a list of all {@code ConnectorUser} entities.
     *
     * <p>This method fetches all the {@code ConnectorUser} records from the persistence layer
     * and returns them as a {@code List}. If no users are found, the method will return an empty
     * {@code List}.
     *
     * @return a {@code List} of all {@code ConnectorUser} entities, or an empty {@code List} if no
     *     users exist
     */
    List<ConnectorUser> findAllUsers();

    /**
     * Deletes the ConnectorUser entity with the specified unique identifier.
     *
     * <p>This method removes the corresponding record from the persistence layer.
     * If no user exists with the given identifier, an exception may be thrown depending on the
     * implementation of the calling service methods.
     *
     * @param identifier the unique identifier of the ConnectorUser to delete; must not be null
     */
    void deleteByUuid(@Nonnull String identifier);

    /**
     * Finds the enabled users holding the given role and locks them until the end of the
     * transaction, so that concurrent changes to these users wait for it. It must be called within
     * a transaction.
     *
     * @param roleName the name of the role, e.g. {@code ROLE_ADMIN}; must not be null
     *
     * @return the enabled users which hold the role
     */
    List<ConnectorUser> findEnabledByRoleNameForUpdate(@Nonnull String roleName);


    /**
     * Checks if a {@code ConnectorUser} entity exists with the given UUID.
     *
     * @param uuid the UUID of the {@code ConnectorUser} to check for existence; must not be null
     *
     * @return {@code true} if a {@code ConnectorUser} with the specified UUID exists, {@code false}
     *     otherwise
     */
    boolean existsByUuid(@Nonnull String uuid);

    /**
     * Checks if a {@code ConnectorUser} entity exists with the specified username.
     *
     * @param username the username of the {@code ConnectorUser} to check for existence; must not be
     *                 null
     *
     * @return {@code true} if a {@code ConnectorUser} with the specified username exists,
     *     {@code false} otherwise
     */
    boolean existsByUsername(@Nonnull String username);

    /**
     * Checks if a {@code ConnectorUser} entity exists with the specified email.
     *
     * @param email the email address of the {@code ConnectorUser} to check for existence; must not
     *              be null
     *
     * @return {@code true} if a {@code ConnectorUser} with the specified email exists,
     *     {@code false} otherwise
     */
    boolean existsByEmail(@Nonnull String email);

    /**
     * Checks if a {@code ConnectorUser} entity exists with the given email and a UUID that is not
     * equal to the provided UUID.
     *
     * @param email the email address of the {@code ConnectorUser} to check for existence; must not
     *              be null
     * @param uuid  the UUID that should not match the {@code ConnectorUser}'s UUID; must not be
     *              null
     *
     * @return {@code true} if a {@code ConnectorUser} with the specified email exists and has a
     *     different UUID than the provided UUID, {@code false} otherwise
     */
    boolean existsByEmailAndUuidNot(@Nonnull String email, @Nonnull String uuid);

    /**
     * Checks if a {@code ConnectorUser} entity exists with the specified username and a UUID that
     * is not equal to the provided UUID.
     *
     * @param username the username of the {@code ConnectorUser} to check for existence; must not be
     *                 null
     * @param uuid     the UUID that should not match the {@code ConnectorUser}'s UUID; must not be
     *                 null
     *
     * @return {@code true} if a {@code ConnectorUser} with the specified username exists and has a
     *     different UUID than the provided UUID, {@code false} otherwise
     */
    boolean existsByUsernameAndUuidNot(@Nonnull String username, @Nonnull String uuid);
}
