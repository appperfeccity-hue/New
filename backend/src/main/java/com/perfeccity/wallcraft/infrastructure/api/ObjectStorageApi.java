package com.perfeccity.wallcraft.infrastructure.api;

import java.util.Optional;

/**
 * One S3-compatible object store with controlled module-level access (S2 §14, DR-40 to DR-47).
 *
 * <p>Every object belongs to exactly one {@link StorageOwner}. Infrastructure provides connectivity only;
 * ownership remains with the owning module. A call made on behalf of an owner from code that does not
 * belong to that owner's module is refused (DR-46).
 */
public interface ObjectStorageApi {

    /** Logical storage owners. Each maps to a separate key prefix and to its owning module package. */
    enum StorageOwner {
        PRODUCT("product"),
        DESIGN("design"),
        PROJECT("project"),
        TPS("tps");

        private final String module;

        StorageOwner(String module) {
            this.module = module;
        }

        public String module() {
            return module;
        }

        public String prefix() {
            return module + "/";
        }
    }

    record StoredObject(StorageOwner owner, String key, String contentType, long sizeBytes, String sha256) {
    }

    StoredObject put(StorageOwner owner, String key, byte[] content, String contentType);

    Optional<byte[]> get(StorageOwner owner, String key);

    void delete(StorageOwner owner, String key);
}
