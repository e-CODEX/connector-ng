/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.persistence.adapter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import eu.ecodex.connector.domain.ConnectorDefaults;
import eu.ecodex.connector.domain.model.link.ConnectorLinkType;
import eu.ecodex.connector.domain.model.link.partner.ConnectorLinkPartnerName;
import eu.ecodex.connector.infrastructure.config.property.link.BackendLinkProperties;
import eu.ecodex.connector.infrastructure.config.property.link.ConnectorLinkProperties;
import eu.ecodex.connector.infrastructure.config.property.link.LinkPartnerDetailProperties;
import eu.ecodex.connector.infrastructure.config.property.link.LinkPartnerProperties;
import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@SuppressWarnings("DataFlowIssue")
@DisplayName("ConnectorPropertyLinkPartnerProvider")
class ConnectorPropertyLinkPartnerProviderTest {
    private static final String HASH_A = "a".repeat(64);
    private static final String HASH_B = "b".repeat(64);

    private LinkPartnerProperties partner(
        String name, boolean enabled, String dn, String... apiKeyHashes) {
        var details = new LinkPartnerDetailProperties();
        details.setEncryptionAlias(name);
        details.setCertificateDn(dn);
        details.setPushAddress(URI.create("http://localhost/" + name));
        details.setApiKeySha256(List.of(apiKeyHashes));

        var partner = new LinkPartnerProperties();
        partner.setName(name);
        partner.setEnabled(enabled);
        partner.setProperties(details);
        return partner;
    }

    private ConnectorPropertyLinkPartnerProvider provider(LinkPartnerProperties... partners) {
        var backend = new BackendLinkProperties();
        backend.setLinkPartners(List.of(partners));
        var properties = new ConnectorLinkProperties();
        properties.setBackend(List.of(backend));
        return new ConnectorPropertyLinkPartnerProvider(properties);
    }

    private ConnectorLinkPartnerName name(String name) {
        return ConnectorLinkPartnerName.builder().name(name).build();
    }

    @Nested
    @DisplayName("registry")
    class Registry {
        @Test
        void should_register_the_configured_partners_and_the_default_ones() {
            var provider = provider(
                partner("backend_alice", true, "cn=alice"),
                partner("backend_bob", true, "cn=bob")
            );

            assertThat(provider.findAll())
                .extracting(partner -> partner.name().name())
                .containsExactlyInAnyOrder(
                    "backend_alice",
                    "backend_bob",
                    ConnectorDefaults.DEFAULT_TEST_BACKEND_NAME,
                    ConnectorDefaults.DEFAULT_GATEWAY_NAME
                );
        }

        @Test
        void should_only_register_the_default_partners_when_no_backend_is_configured() {
            var properties = new ConnectorLinkProperties();
            properties.setBackend(null);

            var provider = new ConnectorPropertyLinkPartnerProvider(properties);

            assertThat(provider.findAll()).hasSize(2);
        }

        @Test
        void should_register_the_configured_partners_as_backends() {
            var provider = provider(partner("backend_alice", true, "cn=alice"));

            assertThat(provider.findByName(name("backend_alice")).type())
                .isEqualTo(ConnectorLinkType.BACKEND);
        }

        @Test
        void should_keep_the_enabled_flag_of_the_partner() {
            var provider = provider(
                partner("backend_alice", true, "cn=alice"),
                partner("backend_bob", false, "cn=bob")
            );

            assertThat(provider.findByName(name("backend_alice")).enabled()).isTrue();
            assertThat(provider.findByName(name("backend_bob")).enabled()).isFalse();
        }

        @Test
        void should_fail_when_a_partner_name_is_duplicated() {
            assertThrows(
                IllegalStateException.class,
                () -> provider(
                    partner("backend_alice", true, "cn=alice"),
                    partner("backend_alice", true, "cn=other")
                )
            );
        }
    }

    @Nested
    @DisplayName("find by name")
    class FindByName {
        @Test
        void should_return_null_when_the_name_is_unknown() {
            assertThat(provider().findByName(name("unknown"))).isNull();
        }

        @Test
        void should_find_the_default_gateway() {
            var gateway = provider().findByName(name(ConnectorDefaults.DEFAULT_GATEWAY_NAME));

            assertThat(gateway.type()).isEqualTo(ConnectorLinkType.GATEWAY);
        }
    }

    @Nested
    @DisplayName("find by certificate DN")
    class FindByCertificateDn {
        @Test
        void should_find_the_partner_with_the_certificate_dn() {
            var provider = provider(partner("backend_alice", true, "cn=alice"));

            assertThat(provider.findByCertificateDn("cn=alice").name().name())
                .isEqualTo("backend_alice");
        }

        @Test
        void should_return_null_when_no_partner_has_the_certificate_dn() {
            var provider = provider(partner("backend_alice", true, "cn=alice"));

            assertThat(provider.findByCertificateDn("cn=mallory")).isNull();
        }

        @Test
        void should_not_match_the_default_partners_which_have_no_certificate() {
            assertThat(provider().findByCertificateDn("cn=anyone")).isNull();
        }
    }

    @Nested
    @DisplayName("find by API key SHA-256")
    class FindByApiKeySha256 {
        @Test
        void should_find_the_partner_owning_the_hash() {
            var provider = provider(
                partner("backend_alice", true, "cn=alice", HASH_A),
                partner("backend_bob", true, "cn=bob", HASH_B)
            );

            assertThat(provider.findByApiKeySha256(HASH_B).name().name())
                .isEqualTo("backend_bob");
        }

        @Test
        void should_find_the_partner_with_any_of_its_hashes() {
            var provider = provider(
                partner("backend_alice", true, "cn=alice", HASH_A, HASH_B)
            );

            assertThat(provider.findByApiKeySha256(HASH_A).name().name())
                .isEqualTo("backend_alice");
            assertThat(provider.findByApiKeySha256(HASH_B).name().name())
                .isEqualTo("backend_alice");
        }

        @Test
        void should_ignore_the_case_of_the_hash() {
            var provider = provider(
                partner("backend_alice", true, "cn=alice", HASH_A.toUpperCase())
            );

            assertThat(provider.findByApiKeySha256(HASH_A)).isNotNull();
            assertThat(provider.findByApiKeySha256(HASH_A.toUpperCase())).isNotNull();
        }

        @Test
        void should_return_null_when_the_hash_is_unknown() {
            var provider = provider(partner("backend_alice", true, "cn=alice", HASH_A));

            assertThat(provider.findByApiKeySha256(HASH_B)).isNull();
        }

        @Test
        void should_return_null_when_no_partner_has_an_api_key() {
            var provider = provider(partner("backend_alice", true, "cn=alice"));

            assertThat(provider.findByApiKeySha256(HASH_A)).isNull();
        }

        @Test
        void should_return_the_disabled_partners_too() {
            var provider = provider(partner("backend_alice", false, "cn=alice", HASH_A));

            assertThat(provider.findByApiKeySha256(HASH_A).enabled()).isFalse();
        }

        @Test
        void should_fail_when_the_same_hash_belongs_to_two_partners() {
            assertThrows(
                IllegalStateException.class,
                () -> provider(
                    partner("backend_alice", true, "cn=alice", HASH_A),
                    partner("backend_bob", true, "cn=bob", HASH_A.toUpperCase())
                )
            );
        }

        @Test
        void should_throw_when_the_hash_is_null() {
            assertThrows(
                NullPointerException.class,
                () -> provider().findByApiKeySha256(null)
            );
        }
    }
}
