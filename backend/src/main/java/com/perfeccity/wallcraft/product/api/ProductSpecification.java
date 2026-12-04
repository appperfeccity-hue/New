package com.perfeccity.wallcraft.product.api;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

/**
 * Immutable view of one SKU's Product Truth. Contains no commercial data (no prices).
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
        Map<String, String> technicalSpecifications) {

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

    /** True when both SKUs share family, category and profile, i.e. differ at most in variant (finish). */
    public boolean sameProfileAs(ProductSpecification other) {
        return familyCode.equals(other.familyCode) && categoryCode.equals(other.categoryCode)
                && profileCode.equals(other.profileCode);
    }
}
