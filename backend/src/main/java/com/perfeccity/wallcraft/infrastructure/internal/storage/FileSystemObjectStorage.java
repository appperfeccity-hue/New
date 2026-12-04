package com.perfeccity.wallcraft.infrastructure.internal.storage;

import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

/** Local filesystem adapter used for development and tests. */
class FileSystemObjectStorage implements ObjectStorageApi {

    private final Path root;

    FileSystemObjectStorage(Path root) {
        this.root = root.toAbsolutePath().normalize();
    }

    @Override
    public StoredObject put(StorageOwner owner, String key, byte[] content, String contentType) {
        OwnershipGuard.verify(owner, key);
        Path target = resolve(owner, key);
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, content);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return new StoredObject(owner, key, contentType, content.length, Checksums.sha256(content));
    }

    @Override
    public Optional<byte[]> get(StorageOwner owner, String key) {
        OwnershipGuard.verify(owner, key);
        Path target = resolve(owner, key);
        if (!Files.exists(target)) {
            return Optional.empty();
        }
        try {
            return Optional.of(Files.readAllBytes(target));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void delete(StorageOwner owner, String key) {
        OwnershipGuard.verify(owner, key);
        try {
            Files.deleteIfExists(resolve(owner, key));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Path resolve(StorageOwner owner, String key) {
        Path path = root.resolve(OwnershipGuard.objectKey(owner, key)).normalize();
        if (!path.startsWith(root)) {
            throw new IllegalArgumentException("Invalid storage key: " + key);
        }
        return path;
    }
}
