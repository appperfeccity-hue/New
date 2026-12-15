package com.perfeccity.wallcraft.infrastructure.internal.storage;

import com.perfeccity.wallcraft.design.internal.storageprobe.DesignStorageProbe;
import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi.StorageOwner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Module-level storage access (DR-40 to DR-46, TR-02): a module may access only its own storage namespace. */
class OwnershipGuardTest {

    @TempDir
    Path root;

    @Test
    void ownerModuleMayWriteAndReadItsOwnObjects() {
        FileSystemObjectStorage storage = new FileSystemObjectStorage(root);
        assertThatCode(() -> DesignStorageProbe.put(storage, StorageOwner.valueOf("DESIGN"), "dxf/a.dxf"))
                .doesNotThrowAnyException();
        assertThatCode(() -> DesignStorageProbe.get(storage, StorageOwner.valueOf("DESIGN"), "dxf/a.dxf"))
                .doesNotThrowAnyException();
    }

    @Test
    void anotherModuleIsRefused() {
        FileSystemObjectStorage storage = new FileSystemObjectStorage(root);
        assertThatThrownBy(() -> DesignStorageProbe.put(storage, StorageOwner.TPS, "documents/x.pdf"))
                .isInstanceOf(SecurityException.class).hasMessageContaining("DR-46");
        assertThatThrownBy(() -> DesignStorageProbe.get(storage, StorageOwner.valueOf("PRODUCT"), "images/x.png"))
                .isInstanceOf(SecurityException.class);
    }

    @Test
    void pathTraversalKeysAreRejected() {
        FileSystemObjectStorage storage = new FileSystemObjectStorage(root);
        assertThatThrownBy(() -> DesignStorageProbe.put(storage, StorageOwner.valueOf("DESIGN"), "../escape"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
