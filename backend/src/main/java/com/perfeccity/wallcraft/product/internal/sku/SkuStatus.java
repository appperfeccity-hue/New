package com.perfeccity.wallcraft.product.internal.sku;

/**
 * SKU lifecycle. Status changes never change {@code skuId} (BR-24). RETIRED is the MVP treatment of
 * "SKU deletion": the record is kept so that the {@code skuId} is never reused (BR-22; Q-15 open).
 */
public enum SkuStatus {
    ACTIVE, INACTIVE, RETIRED
}
