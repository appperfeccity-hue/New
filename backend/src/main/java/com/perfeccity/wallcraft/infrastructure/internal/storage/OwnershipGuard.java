package com.perfeccity.wallcraft.infrastructure.internal.storage;

import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi.StorageOwner;

import java.util.Optional;

/**
 * Enforces module-level storage access (DR-45, DR-46): the first application frame outside the
 * infrastructure module must belong to the module that owns the storage namespace.
 */
final class OwnershipGuard {

    private static final String ROOT = "com.perfeccity.wallcraft.";
    private static final String INFRASTRUCTURE = ROOT + "infrastructure.";

    private OwnershipGuard() {
    }

    static void verify(StorageOwner owner, String key) {
        if (key == null || key.isBlank() || key.contains("..") || key.startsWith("/")) {
            throw new IllegalArgumentException("Invalid storage key: " + key);
        }
        Optional<String> caller = StackWalker.getInstance().walk(frames -> frames
                .map(StackWalker.StackFrame::getClassName)
                .filter(name -> name.startsWith(ROOT) && !name.startsWith(INFRASTRUCTURE))
                .findFirst());
        caller.ifPresent(className -> {
            String expected = ROOT + owner.module() + ".";
            if (!className.startsWith(expected)) {
                throw new SecurityException("Module code " + className
                        + " may not access storage owned by " + owner + " (DR-46)");
            }
        });
    }

    static String objectKey(StorageOwner owner, String key) {
        return owner.prefix() + key;
    }
}
