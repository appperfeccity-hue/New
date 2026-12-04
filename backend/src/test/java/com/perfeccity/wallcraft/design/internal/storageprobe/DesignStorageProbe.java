package com.perfeccity.wallcraft.design.internal.storageprobe;

import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi;
import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi.StorageOwner;

/** Test helper: storage calls originating from Design module code (DR-45, DR-46). */
public final class DesignStorageProbe {

    private DesignStorageProbe() {
    }

    public static void put(ObjectStorageApi storage, StorageOwner owner, String key) {
        storage.put(owner, key, new byte[]{1, 2, 3}, "application/octet-stream");
    }

    public static void get(ObjectStorageApi storage, StorageOwner owner, String key) {
        storage.get(owner, key);
    }
}
