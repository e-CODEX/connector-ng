/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.provider;

import eu.ecodex.connector.application.port.spi.link.ConnectorLinkPartnerProvider;
import eu.ecodex.connector.domain.ConnectorDefaults;
import eu.ecodex.connector.domain.model.link.ConnectorConfigurationSource;
import eu.ecodex.connector.domain.model.link.ConnectorLinkType;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartner;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartnerName;
import eu.ecodex.connector.infrastructure.config.property.link.ConnectorLinkProperties;
import eu.ecodex.connector.infrastructure.config.property.link.LinkPartnerProperties;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Default implementation of {@link ConnectorLinkPartnerProvider}.
 */
@Slf4j
@Component
public class ConnectorPropertyLinkPartnerProvider implements ConnectorLinkPartnerProvider {
    private final Map<ConnectorLinkPartnerName, ConnectorLinkPartner> partners;
    private final Map<String, ConnectorLinkPartner> partnersByApiKeySha256;

    /**
     * Constructs an instance of {@code ConnectorLinkPartnerRepositoryImpl} by initializing a
     * registry of link partners from the provided {@link ConnectorLinkProperties}.
     *
     * <p>The registry is a read-only map of {@link ConnectorLinkPartnerName} to
     * {@link ConnectorLinkPartner}, populated based on the configuration details from backend
     * components.
     *
     * @param properties The {@link ConnectorLinkProperties} containing backend link partner
     *                   configurations required to populate the registry.
     */
    public ConnectorPropertyLinkPartnerProvider(ConnectorLinkProperties properties) {
        log.info("Initializing link partner registry");

        var partnersMap = new HashMap<ConnectorLinkPartnerName, ConnectorLinkPartner>();
        var apiKeysMap = new HashMap<String, ConnectorLinkPartner>();

        // backend partners
        var backendList = properties.getBackend();
        if (backendList != null) {
            for (var backendProperties : backendList) {
                for (var partnerProperties : backendProperties.getLinkPartners()) {
                    var name = ConnectorLinkPartnerName.builder()
                                                       .name(partnerProperties.getName())
                                                       .build();
                    checkNoDuplicateName(partnersMap, name);
                    var partner = toDomain(partnerProperties);
                    partnersMap.put(name, partner);
                    registerApiKeys(apiKeysMap, partnerProperties, partner);
                }
            }
        }

        var testMessageBackend = createDefaultTestMessageLinkPartner();
        partnersMap.put(testMessageBackend.name(), testMessageBackend);

        var gatewayPartner = createDefaultGatewayLinkPartner();
        partnersMap.put(gatewayPartner.name(), gatewayPartner);

        this.partners = Collections.unmodifiableMap(partnersMap);
        this.partnersByApiKeySha256 = Collections.unmodifiableMap(apiKeysMap);
    }

    @Override
    public ConnectorLinkPartner findByName(@NonNull ConnectorLinkPartnerName name) {
        return this.partners.getOrDefault(name, null);
    }

    @Override
    public ConnectorLinkPartner findByCertificateDn(@NonNull String certificateDn) {
        return this.partners.values().stream()
                            .filter(partner -> Objects.equals(
                                partner.certificateDn(),
                                certificateDn
                            ))
                            .findFirst()
                            .orElse(null);
    }

    @Override
    public ConnectorLinkPartner findByApiKeySha256(@NonNull String apiKeySha256) {
        var candidate = apiKeySha256.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8);
        ConnectorLinkPartner found = null;

        for (var entry : this.partnersByApiKeySha256.entrySet()) {
            var expected = entry.getKey().getBytes(StandardCharsets.UTF_8);
            if (MessageDigest.isEqual(expected, candidate)) {
                found = entry.getValue();
            }
        }

        return found;
    }

    @Override
    public Set<String> findLinkPartnerApiKeys(@NonNull ConnectorLinkPartnerName partner) {
       var keysByPartner = partnersByApiKeySha256.entrySet().stream()
            .collect(Collectors.groupingBy(
                entry -> entry.getValue().name().name(),
                Collectors.mapping(Map.Entry::getKey, Collectors.toUnmodifiableSet())));

        return keysByPartner.getOrDefault(partner.name(), Set.of());
    }

    private void registerApiKeys(
        Map<String, ConnectorLinkPartner> apiKeysMap,
        LinkPartnerProperties partnerProperties,
        ConnectorLinkPartner partner) {
        var hashes = partnerProperties.getProperties().getApiKeySha256();

        if (hashes == null) {
            return;
        }

        for (var hash : hashes) {
            var normalized = hash.toLowerCase(Locale.ROOT);
            var previous = apiKeysMap.put(normalized, partner);
            if (previous != null) {
                throw new IllegalStateException(
                    "The same API key is configured for several link partners: '"
                        + previous.name().name() + "' and '" + partner.name().name() + "'."
                );
            }
        }
    }

    private void checkNoDuplicateName(
        Map<ConnectorLinkPartnerName, ?> map,
        ConnectorLinkPartnerName name) {
        if (map.containsKey(name)) {
            throw new IllegalStateException(
                "Duplicate link partner name detected during registry initialisation: '"
                    + name.name() + "'. Each partner name must be unique across backend."
            );
        }
    }

    @Override
    public List<ConnectorLinkPartner> findAll() {
        return partners.values().stream().toList();
    }

    private ConnectorLinkPartner createDefaultGatewayLinkPartner() {
        var partnerName = ConnectorLinkPartnerName.builder()
                                                  .name(ConnectorDefaults.DEFAULT_GATEWAY_NAME)
                                                  .build();
        return ConnectorLinkPartner
            .builder()
            .name(partnerName)
            .description("Default gateway")
            .enabled(true)
            .type(ConnectorLinkType.GATEWAY)
            .source(ConnectorConfigurationSource.APPLICATION)
            .senderMode(null)
            .encryptionAlias(null)
            .pushAddress(null)
            .certificateDn(null)
            .build();
    }

    private ConnectorLinkPartner createDefaultTestMessageLinkPartner() {
        var partnerName = ConnectorLinkPartnerName.builder()
                                                  .name(ConnectorDefaults.DEFAULT_TEST_BACKEND_NAME)
                                                  .build();
        return ConnectorLinkPartner
            .builder()
            .name(partnerName)
            .description("Default test message backend")
            .enabled(true)
            .type(ConnectorLinkType.BACKEND)
            .source(ConnectorConfigurationSource.APPLICATION)
            .senderMode(null)
            .encryptionAlias(null)
            .pushAddress(null)
            .certificateDn(null)
            .build();
    }

    private ConnectorLinkPartner toDomain(LinkPartnerProperties properties) {
        var linkPartnerName = ConnectorLinkPartnerName
            .builder()
            .name(properties.getName())
            .build();

        return ConnectorLinkPartner
            .builder()
            .name(linkPartnerName)
            .description(properties.getDescription())
            .enabled(properties.isEnabled())
            .type(ConnectorLinkType.BACKEND)
            .source(ConnectorConfigurationSource.IMPLEMENTATION)
            .senderMode(properties.getSenderMode())
            .encryptionAlias(properties.getProperties().getEncryptionAlias())
            .pushAddress(properties.getProperties().getPushAddress())
            .certificateDn(properties.getProperties().getCertificateDn())
            .pushProtocol(properties.getProperties().getPushProtocol())
            .build();
    }

    @PostConstruct
    void init() {
        this.partners
            .forEach((name, partner) ->
                         log.info("Registered link partner: {} - {}", name, partner)
            );
    }
}
