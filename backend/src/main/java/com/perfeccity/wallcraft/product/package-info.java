/**
 * Product — business-authority module. Authority: Admin. Truth Domain: Product Truth.
 *
 * <p>Owns the authoritative SKU Product Master: identity ({@code skuId}), family, category, profile and variant
 * masters, attributes, dimensions and coverage, finish and colour, technical specifications, permitted BOM
 * classification and the Canonical Parameter Dictionary registry. Other modules read Product Truth only through
 * {@code product :: api} and can never modify it (DR-10).
 */
@ApplicationModule(displayName = "Product (Admin · Product Truth)", allowedDependencies = {"infrastructure :: api"})
package com.perfeccity.wallcraft.product;

import org.springframework.modulith.ApplicationModule;
