package com.perfeccity.wallcraft.product.api;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Product-owned lock of Product Roles at Design publication (G2-R5, ADR AB-01, approved 2026-12-28). It can only move
 * a SKU from unlocked to locked. It cannot set, change or clear a role, and a lock is never released. Only the design
 * module may use it.
 */
public interface ProductRoleLockApi {

    /**
     * Locks the role of each SKU, or confirms an existing lock, inside the caller's transaction. Every SKU is checked
     * first and nothing is locked if one fails.
     *
     * @return the locked role per skuId
     * @throws RoleLockRejected with the reason for every SKU that cannot be locked
     */
    Map<String, ProductRole> lockForPublication(Collection<String> skuIds);

    /** No lock was taken. */
    class RoleLockRejected extends RuntimeException {

        private final transient List<String> reasons;

        public RoleLockRejected(List<String> reasons) {
            super("Product Roles cannot be locked: " + String.join("; ", reasons));
            this.reasons = List.copyOf(reasons);
        }

        public List<String> reasons() {
            return reasons;
        }
    }
}
