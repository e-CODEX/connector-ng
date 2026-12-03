/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.application.service.link;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.application.exception.linkpartner.ConnectorLinkPartnerException;
import eu.ecodex.connector.application.port.spi.link.ConnectorLinkPartnerProvider;
import eu.ecodex.connector.domain.model.link.ConnectorLinkType;
import eu.ecodex.connector.link.LinkPartnerTestFixtures;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@SuppressWarnings("DataFlowIssue")

@ExtendWith(MockitoExtension.class)
@DisplayName("ConnectorFindLinkPartnerService")
public class ConnectorFindLinkPartnerServiceTest {
    @Mock
    private ConnectorLinkPartnerProvider linkPartnerProvider;

    @InjectMocks
    private ConnectorFindLinkPartnerService findLinkPartnerService;

    @Nested
    @DisplayName("find by certificate DN")
    class FindByCertificateDn {
        @Test
        void should_return_the_matching_link_partner() {
            when(linkPartnerProvider.findByCertificateDn("cn=alice"))
                .thenReturn(LinkPartnerTestFixtures.createAliceBackendLinkPartner());

            var linkPartner = findLinkPartnerService.findByCertificateDn("cn=alice");

            assertThat(linkPartner).isNotNull();
            assertThat(linkPartner.name().name()).isEqualTo(LinkPartnerTestFixtures.ALICE_BACKEND_NAME);
            assertThat(linkPartner.certificateDn()).isEqualTo("cn=alice");
        }

        @Test
        void should_fail_when_no_link_partner_matches() {
            when(linkPartnerProvider.findByCertificateDn("cn=alice")).thenReturn(null);

            assertThrows(
                ConnectorLinkPartnerException.class,
                () -> findLinkPartnerService.findByCertificateDn("cn=alice")
            );
        }

        @Test
        void should_fail_when_the_matching_link_partner_is_disabled() {
            var disabled = LinkPartnerTestFixtures.createAliceBackendLinkPartner()
                                                  .toBuilder()
                                                  .enabled(false)
                                                  .build();
            when(linkPartnerProvider.findByCertificateDn("cn=alice")).thenReturn(disabled);

            assertThrows(
                ConnectorLinkPartnerException.class,
                () -> findLinkPartnerService.findByCertificateDn("cn=alice")
            );
        }

        @Test
        void should_fail_when_the_certificate_dn_is_null() {
            assertThrows(
                NullPointerException.class,
                () -> findLinkPartnerService.findByCertificateDn(null)
            );
        }
    }

    @Nested
    @DisplayName("find by API key")
    class FindByApiKey {
        private String sha256Of(String value) throws Exception {
            var digest = MessageDigest.getInstance("SHA-256")
                                      .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        }

        @Test
        void should_return_the_link_partner_owning_the_key() throws Exception {
            when(linkPartnerProvider.findByApiKeySha256(sha256Of("my-api-key")))
                .thenReturn(LinkPartnerTestFixtures.createAliceBackendLinkPartner());

            var linkPartner = findLinkPartnerService.findByApiKey("my-api-key");

            assertThat(linkPartner.name().name()).isEqualTo(LinkPartnerTestFixtures.ALICE_BACKEND_NAME);
        }

        @Test
        void should_fail_when_the_key_is_unknown() throws Exception {
            when(linkPartnerProvider.findByApiKeySha256(sha256Of("my-api-key")))
                .thenReturn(null);

            assertThrows(
                ConnectorLinkPartnerException.class,
                () -> findLinkPartnerService.findByApiKey("my-api-key")
            );
        }

        @Test
        void should_fail_when_the_link_partner_is_disabled() throws Exception {
            when(linkPartnerProvider.findByApiKeySha256(sha256Of("my-api-key")))
                .thenReturn(LinkPartnerTestFixtures.createAliceBackendLinkPartner()
                                                   .toBuilder().enabled(false).build());

            assertThrows(
                ConnectorLinkPartnerException.class,
                () -> findLinkPartnerService.findByApiKey("my-api-key")
            );
        }

        @Test
        void should_fail_when_the_link_partner_is_not_a_backend() throws Exception {
            when(linkPartnerProvider.findByApiKeySha256(sha256Of("my-api-key")))
                .thenReturn(LinkPartnerTestFixtures.createAliceBackendLinkPartner()
                                                   .toBuilder()
                                                   .type(ConnectorLinkType.GATEWAY)
                                                   .build());

            assertThrows(
                ConnectorLinkPartnerException.class,
                () -> findLinkPartnerService.findByApiKey("my-api-key")
            );
        }
    }
}
