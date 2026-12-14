/*
 * Copyright 2026 European Union Agency for the Operational Management of Large-Scale IT Systems
 * in the Area of Freedom, Security and Justice (eu-LISA)
 *
 * Licensed under the EUPL, Version 1.2 or – as soon they will be approved by the
 * European Commission - subsequent versions of the EUPL (the "Licence");
 * You may not use this work except in compliance with the Licence.
 * You may obtain a copy at: https://joinup.ec.europa.eu/software/page/eupl
 */

package eu.ecodex.connector.infrastructure.adapter.out.health;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import eu.ecodex.connector.infrastructure.config.property.filestorage.ConnectorFileStorageProperties;
import eu.ecodex.connector.infrastructure.config.property.filestorage.ConnectorS3ProviderProperties;
import java.time.Duration;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.boot.health.contributor.Status;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;

@DisplayName("ConnectorStorageHealthIndicator")
class ConnectorStorageHealthIndicatorTest {
    private static final String BUCKET = "connector-bucket";

    private final S3Client s3Client = mock(S3Client.class);
    private ConnectorStorageHealthIndicator indicator;

    @BeforeEach
    void setUp() {
        var s3 = mock(ConnectorS3ProviderProperties.class);
        when(s3.bucket()).thenReturn(BUCKET);
        var properties = mock(ConnectorFileStorageProperties.class);
        when(properties.s3()).thenReturn(s3);

        indicator = new ConnectorStorageHealthIndicator(s3Client, properties);
    }

    @Test
    void should_be_up_when_the_bucket_can_be_reached() {
        var health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails())
            .containsEntry("type", "s3")
            .containsEntry("bucket", BUCKET);
    }

    @Test
    void should_check_the_bucket_with_a_short_timeout() {
        indicator.health();

        ArgumentCaptor<Consumer<HeadBucketRequest.Builder>> captor =
            ArgumentCaptor.captor();
        verify(s3Client).headBucket(captor.capture());
        var builder = HeadBucketRequest.builder();
        captor.getValue().accept(builder);
        var request = builder.build();

        assertThat(request.bucket()).isEqualTo(BUCKET);
        assertThat(request.overrideConfiguration()).isPresent();
        assertThat(request.overrideConfiguration().get().apiCallTimeout())
            .contains(Duration.ofSeconds(3));
    }

    @Test
    void should_be_down_when_the_bucket_cannot_be_reached() {
        doThrow(new IllegalStateException("storage down"))
            .when(s3Client).headBucket(ArgumentMatchers.<Consumer<HeadBucketRequest.Builder>>any());

        var health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.DOWN);
        assertThat(health.getDetails()).containsKey("error");
    }
}
