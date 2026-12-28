package com.perfeccity.wallcraft.product.internal.sku;

import com.perfeccity.wallcraft.product.api.ProductRole;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Permanent lock of a SKU's Product Role, taken at Design publication (G2-R5, AB-01). Holds no Design data. */
@Entity
@Table(name = "sku_role_lock", schema = "product")
public class SkuRoleLock {

    @Id
    @Column(name = "sku_id")
    private String skuId;

    @Enumerated(EnumType.STRING)
    @Column(name = "locked_role", nullable = false, updatable = false)
    private ProductRole lockedRole;

    @Column(name = "locked_at", nullable = false, updatable = false)
    private Instant lockedAt;

    protected SkuRoleLock() {
    }

    public SkuRoleLock(String skuId, ProductRole lockedRole) {
        this.skuId = skuId;
        this.lockedRole = lockedRole;
        this.lockedAt = Instant.now();
    }

    public String getSkuId() {
        return skuId;
    }

    public ProductRole getLockedRole() {
        return lockedRole;
    }
}
