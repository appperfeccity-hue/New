package com.perfeccity.wallcraft.product.internal.service;

import com.perfeccity.wallcraft.product.internal.attributes.SkuAttributes;

/** Commands accepted by the SKU Master (Admin authority). */
public final class SkuCommands {

    private SkuCommands() {
    }

    public record CreateSku(String familyCode, String categoryCode, String profileCode, String variantCode,
                            SkuAttributes attributes) {
    }

    /**
     * Edit of an existing SKU. Identity-generating attributes may be echoed back unchanged; any attempt to change
     * one of them is blocked (BR-87b).
     */
    public record UpdateSku(String familyCode, String categoryCode, String profileCode, String variantCode,
                            SkuAttributes attributes) {
    }
}
