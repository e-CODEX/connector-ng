/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter.user;

import eu.ecodex.connector.application.exception.role.ConnectorRoleNotFoundException;
import eu.ecodex.connector.application.exception.user.ConnectorUserNotFoundException;
import eu.ecodex.connector.application.port.spi.auth.user.ConnectorUserRepository;
import eu.ecodex.connector.domain.model.user.ConnectorRole;
import eu.ecodex.connector.domain.model.user.ConnectorUser;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.user.ConnectorRoleEntity;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.entity.user.ConnectorUserEntity;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.repository.auth.ConnectorUserJpaRepository;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.repository.auth.ConnectorUserRefreshTokenJpaRepository;
import eu.ecodex.connector.infrastructure.adapter.out.persistence.db.repository.auth.ConnectorUserRoleJpaRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


/**
 * RDBMS implementation of {@link ConnectorUserRepository}.
 */
@Service
public class ConnectorDBUserRepository implements ConnectorUserRepository {
    private final ConnectorUserJpaRepository jpaRepository;
    private final ConnectorUserRoleJpaRepository roleRepository;
    private final ConnectorUserRefreshTokenJpaRepository refreshTokenRepository;

    /**
     * Constructs an instance of ConnectorUserRepositoryImpl.
     *
     * @param jpaRepository          the repository for managing ConnectorUser entities
     * @param roleRepository         the repository for managing ConnectorRole entities
     * @param refreshTokenRepository the repository for managing ConnectorRefreshToken entities
     */
    public ConnectorDBUserRepository(
        ConnectorUserJpaRepository jpaRepository,
        ConnectorUserRoleJpaRepository roleRepository,
        ConnectorUserRefreshTokenJpaRepository refreshTokenRepository) {
        this.jpaRepository = jpaRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Override
    public ConnectorUser save(@NonNull ConnectorUser domainUser) {
        // TODO check if this call could be optimized
        var existing = jpaRepository.findByUuid(domainUser.uuid());

        ConnectorUserEntity entity;
        if (existing.isPresent()) {
            entity = existing.get();
            toEntity(entity, domainUser);
        } else {
            entity = toEntity(domainUser);
        }
        var saved = jpaRepository.save(entity);
        return ConnectorUserMapper.toDomain(saved);
    }

    @Override
    public Optional<ConnectorUser> findByUuid(@NonNull String identifier) {
        return jpaRepository.findByUuid(identifier).map(ConnectorUserMapper::toDomain);
    }

    @Override
    public Optional<ConnectorUser> findByUsername(@NonNull String username) {
        var found = jpaRepository.findByUsername(username);
        return found.map(ConnectorUserMapper::toDomain);
    }

    @Override
    public Optional<ConnectorUser> findByUsernameAndActive(
        @NonNull String username,
        boolean active) {
        var found = jpaRepository.findByUsernameAndEnabled(username, active);
        return found.map(ConnectorUserMapper::toDomain);
    }

    @Override
    public List<ConnectorUser> findAllUsers() {
        return jpaRepository
            .findAll()
            .stream()
            .map(ConnectorUserMapper::toDomain)
            .toList();
    }

    @Override
    @Transactional
    public void deleteByUuid(@NonNull String identifier) {
        var entity = jpaRepository.findByUuid(identifier).orElseThrow(
            () -> new ConnectorUserNotFoundException("No user found by identifier " + identifier));
        refreshTokenRepository.deleteByUser_Uuid(entity.getUuid());
        jpaRepository.delete(entity);
    }

    @Override
    @Transactional
    public List<ConnectorUser> findEnabledByRoleNameForUpdate(@NonNull String roleName) {
        return jpaRepository.findEnabledByRoleNameForUpdate(roleName)
            .stream()
            .map(ConnectorUserMapper::toDomain)
            .toList();
    }

    @Override
    public boolean existsByUuid(@NonNull String uuid) {
        return jpaRepository.existsByUuid(uuid);
    }

    @Override
    public boolean existsByUsername(@NonNull String username) {
        return jpaRepository.existsByUsername(username);
    }

    @Override
    public boolean existsByEmail(@NonNull String email) {
        return jpaRepository.existsByEmail(email);
    }

    @Override
    public boolean existsByEmailAndUuidNot(@NonNull String email, @NonNull String identifier) {
        return jpaRepository.existsByEmailAndUuidNot(email, identifier);
    }

    @Override
    public boolean existsByUsernameAndUuidNot(
        @NonNull String username,
        @NonNull String identifier) {
        return jpaRepository.existsByUsernameAndUuidNot(username, identifier);
    }

    /**
     * Converts a domain user model into a JPA entity representation.
     *
     * @param domainUser the domain-level user object to be converted
     *
     * @return a {@code ConnectorUserEntity} object representing the JPA entity
     */
    private ConnectorUserEntity toEntity(@NonNull ConnectorUser domainUser) {
        return ConnectorUserEntity.builder()
            .uuid(domainUser.uuid())
            .username(domainUser.username())
            .password(domainUser.password())
            .email(domainUser.email())
            .enabled(domainUser.enabled())
            .mustChangePassword(domainUser.mustChangePassword())
            .roles(toUserRoles(domainUser.roles()))
            .build();
    }


    /**
     * Converts a domain user model into a JPA entity representation.
     *
     * @param entity     the JPA entity to be updated
     * @param domainUser the domain-level user object to be converted
     */
    private void toEntity(@NonNull ConnectorUserEntity entity, @NonNull ConnectorUser domainUser) {
        entity.setUuid(domainUser.uuid());
        entity.setPassword(domainUser.password());
        entity.setEnabled(domainUser.enabled());
        entity.setUsername(domainUser.username());
        entity.setEmail(domainUser.email());
        entity.setMustChangePassword(domainUser.mustChangePassword());
        entity.setRoles(toUserRoles(domainUser.roles()));
    }

    /**
     * Converts a set of domain-level user roles into a set of JPA role entities.
     *
     * @param domainUserRoles the set of {@code ConnectorRole} objects representing the domain user
     *                        roles to be converted; can be {@code null}.
     *
     * @return a {@code Set} of {@code ConnectorRoleEntity} representing the JPA role entities, or
     *     {@code null} if the input is {@code null}.
     */
    private Set<ConnectorRoleEntity> toUserRoles(Set<ConnectorRole> domainUserRoles) {
        if (domainUserRoles == null) {
            return null;
        }
        var rolesNames = domainUserRoles.stream()
            .map(ConnectorRole::name)
            .collect(Collectors.toUnmodifiableSet());

        var roles = roleRepository.findByNameIn(rolesNames);

        var foundNames = roles.stream()
            .map(ConnectorRoleEntity::getName)
            .collect(Collectors.toSet());
        var missingNames = rolesNames.stream()
            .filter(name -> !foundNames.contains(name))
            .sorted()
            .toList();

        if (!missingNames.isEmpty()) {
            throw new ConnectorRoleNotFoundException("No role found by name " + missingNames);
        }

        return roles;
    }
}
