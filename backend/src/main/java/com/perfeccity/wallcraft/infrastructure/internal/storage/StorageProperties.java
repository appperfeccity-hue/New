package com.perfeccity.wallcraft.infrastructure.internal.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "wallcraft.storage")
public record StorageProperties(
        String type,
        String localRoot,
        String bucket,
        String endpoint,
        String region,
        String accessKey,
        String secretKey,
        boolean pathStyleAccess) {

    public StorageProperties {
        if (type == null || type.isBlank()) {
            type = "filesystem";
        }
        if (localRoot == null || localRoot.isBlank()) {
            localRoot = System.getProperty("java.io.tmpdir") + "/wallcraft-storage";
        }
        if (bucket == null || bucket.isBlank()) {
            bucket = "wallcraft";
        }
        if (region == null || region.isBlank()) {
            region = "ap-south-1";
        }
    }
}
