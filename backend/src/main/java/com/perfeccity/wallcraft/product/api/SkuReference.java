package com.perfeccity.wallcraft.product.api;

/** Lightweight immutable reference to a SKU. {@code skuId} is the only product identifier (BR-89). */
public record SkuReference(String skuId, String name, String status) {

    public boolean active() {
        return "ACTIVE".equals(status);
    }
}
