package com.perfeccity.wallcraft.product.internal.attributes;

import com.perfeccity.wallcraft.product.api.OptionLighting;
import com.perfeccity.wallcraft.product.api.ProductClearance;
import com.perfeccity.wallcraft.product.api.ProductRole;
import com.perfeccity.wallcraft.product.api.ProductSpecification.BomClassification;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Set;

/** Ordinary (non-identity-generating) SKU attributes. */
public record SkuAttributes(
        String name,
        String description,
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

    public SkuAttributes {
        permittedClassifications = permittedClassifications == null ? Set.of() : Set.copyOf(permittedClassifications);
        technicalSpecifications = technicalSpecifications == null ? Map.of() : Map.copyOf(technicalSpecifications);
        colourOfSkuId = colourOfSkuId == null || colourOfSkuId.isBlank() ? null : colourOfSkuId.trim();
    }
}
