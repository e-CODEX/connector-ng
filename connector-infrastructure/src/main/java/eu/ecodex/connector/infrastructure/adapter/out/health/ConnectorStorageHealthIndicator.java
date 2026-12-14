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

import eu.ecodex.connector.infrastructure.config.property.filestorage.ConnectorFileStorageProperties;
import java.time.Duration;
import org.springframework.boot.health.contributor.AbstractHealthIndicator;
import org.springframework.boot.health.contributor.Health;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * Reports whether the S3 bucket in which the files of the messages are stored can be reached.
 *
 * <p>The check is a {@code HEAD} request on the bucket, with a short timeout so that an
 * unreachable storage does not hold the health request for long. It is the {@code storage}
 * component of the health endpoint.
 */
@Component("storageHealthIndicator")
public class ConnectorStorageHealthIndicator extends AbstractHealthIndicator {
    private static final Duration TIMEOUT = Duration.ofSeconds(3);

    private final S3Client s3Client;
    private final ConnectorFileStorageProperties storageProperties;

    /**
     * Creates the indicator.
     *
     * @param s3Client          the client of the storage
     * @param storageProperties the properties which name the bucket
     */
    public ConnectorStorageHealthIndicator(
        S3Client s3Client,
        ConnectorFileStorageProperties storageProperties) {
        super("Storage health check failed");
        this.s3Client = s3Client;
        this.storageProperties = storageProperties;
    }

    @Override
    protected void doHealthCheck(Health.Builder builder) {
        var bucket = storageProperties.s3().bucket();

        s3Client.headBucket(
            request -> request.bucket(bucket)
                              .overrideConfiguration(configuration -> configuration
                                  .apiCallTimeout(TIMEOUT))
        );

        builder.up().withDetail("type", "s3").withDetail("bucket", bucket);
    }
}
