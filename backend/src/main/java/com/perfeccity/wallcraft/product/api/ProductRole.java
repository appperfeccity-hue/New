package com.perfeccity.wallcraft.product.api;

/**
 * Role of a SKU in its PRIMARY use (OD-C12, G2-R1 to G2-R4). Assigned by Admin, owned by Product Truth and never
 * derived from another attribute.
 */
public enum ProductRole {
    /** A wall panel that owns the primary face of a Zone. */
    PANEL,
    /** A product that belongs to a wall panel, such as a connector or trim. */
    SUPPORTING_PRODUCT
}
