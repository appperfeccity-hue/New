package com.perfeccity.wallcraft.infrastructure.internal.storage;

import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;

import java.net.URI;
import java.nio.file.Path;

@Configuration(proxyBeanMethods = false)
class StorageConfiguration {

    @Bean
    ObjectStorageApi objectStorageApi(StorageProperties properties) {
        if ("s3".equalsIgnoreCase(properties.type())) {
            S3ClientBuilder builder = S3Client.builder()
                    .region(Region.of(properties.region()))
                    .forcePathStyle(properties.pathStyleAccess());
            if (properties.endpoint() != null && !properties.endpoint().isBlank()) {
                builder.endpointOverride(URI.create(properties.endpoint()));
            }
            if (properties.accessKey() != null && !properties.accessKey().isBlank()) {
                builder.credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(properties.accessKey(), properties.secretKey())));
            } else {
                builder.credentialsProvider(DefaultCredentialsProvider.builder().build());
            }
            return new S3ObjectStorage(builder.build(), properties.bucket());
        }
        return new FileSystemObjectStorage(Path.of(properties.localRoot()));
    }
}
