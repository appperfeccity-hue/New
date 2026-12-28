package com.perfeccity.wallcraft.product.api;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

/**
 * Immutable view of one SKU's Product Truth. Contains no commercial data (no prices).
 *
 * @param primaryRole   role in PRIMARY use; null when not assigned or not applicable
 * @param colourOfSkuId the main SKU this one is a colour of, as linked by Admin; null for a main or unlinked SKU
 * @param clearance     recorded clearance statement; null when not recorded
 * @param optionLighting which light an OPTION product belongs to, if any; null when not recorded
 */
public record ProductSpecification(
        String skuId,
        String familyCode,
        String categoryCode,
        String profileCode,
        String variantCode,
        String name,
        String description,
        String status,
        BigDecimal widthMm,
        BigDecimal heightMm,
        BigDecimal thicknessMm,
        BigDecimal coverageSqm,
        String unitOfMeasure,
        String finishCode,
        String colourName,
        String colourHex,
        String material,
        boolean installationProduct,
        Set<BomClassification> permittedClassifications,
        Map<String, String> technicalSpecifications,
        ProductRole primaryRole,
        String colourOfSkuId,
        ProductClearance clearance,
        OptionLighting optionLighting) {

    /**
     * BOM classes (BR-93 to BR-95). Installation Products are cross-cutting and NOT a fourth class (BR-97).
     */
    public enum BomClassification {
        PRIMARY, OPTION, ADD_ON
    }

    public ProductSpecification {
        permittedClassifications = Set.copyOf(permittedClassifications);
        technicalSpecifications = Map.copyOf(technicalSpecifications);
    }

    public boolean active() {
        return "ACTIVE".equals(status);
    }

    public boolean permits(BomClassification classification) {
        return permittedClassifications.contains(classification);
    }

    public SkuReference reference() {
        return new SkuReference(skuId, name, status);
    }
}
