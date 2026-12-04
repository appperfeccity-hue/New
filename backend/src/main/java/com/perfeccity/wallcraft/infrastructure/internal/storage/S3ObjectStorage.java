package com.perfeccity.wallcraft.infrastructure.internal.storage;

import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.util.Optional;

/** S3-compatible adapter (AWS S3, MinIO or any compatible provider). */
class S3ObjectStorage implements ObjectStorageApi {

    private final S3Client client;
    private final String bucket;
    private volatile boolean bucketVerified;

    S3ObjectStorage(S3Client client, String bucket) {
        this.client = client;
        this.bucket = bucket;
    }

    @Override
    public StoredObject put(StorageOwner owner, String key, byte[] content, String contentType) {
        OwnershipGuard.verify(owner, key);
        ensureBucket();
        client.putObject(b -> b.bucket(bucket).key(OwnershipGuard.objectKey(owner, key)).contentType(contentType),
                RequestBody.fromBytes(content));
        return new StoredObject(owner, key, contentType, content.length, Checksums.sha256(content));
    }

    @Override
    public Optional<byte[]> get(StorageOwner owner, String key) {
        OwnershipGuard.verify(owner, key);
        ensureBucket();
        try {
            return Optional.of(client.getObjectAsBytes(b -> b.bucket(bucket).key(OwnershipGuard.objectKey(owner, key)))
                    .asByteArray());
        } catch (NoSuchKeyException e) {
            return Optional.empty();
        }
    }

    @Override
    public void delete(StorageOwner owner, String key) {
        OwnershipGuard.verify(owner, key);
        ensureBucket();
        client.deleteObject(b -> b.bucket(bucket).key(OwnershipGuard.objectKey(owner, key)));
    }

    private void ensureBucket() {
        if (bucketVerified) {
            return;
        }
        synchronized (this) {
            if (bucketVerified) {
                return;
            }
            try {
                client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
            } catch (NoSuchBucketException e) {
                client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
            } catch (S3Exception e) {
                if (e.statusCode() != 404) {
                    throw e;
                }
                client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
            }
            bucketVerified = true;
        }
    }
}
