package com.perfeccity.wallcraft.product.internal.persistence;

import com.perfeccity.wallcraft.product.internal.sku.SkuRoleLock;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SkuRoleLockRepository extends JpaRepository<SkuRoleLock, String> {
}
