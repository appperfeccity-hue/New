package com.perfeccity.wallcraft.design.internal.skuassociation;

import com.perfeccity.wallcraft.product.api.ProductQueryApi;
import com.perfeccity.wallcraft.product.api.ProductSpecification;
import com.perfeccity.wallcraft.product.api.ProductSpecification.BomClassification;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Validates SKU references against Product Truth, read through {@code product :: api} only. The design module never
 * changes a SKU or its permitted classification (BR-99, AC-38).
 */
@Component
public class SkuAssociationValidator {

    private final ProductQueryApi products;

    public SkuAssociationValidator(ProductQueryApi products) {
        this.products = products;
    }

    public Map<String, ProductSpecification> load(Collection<String> skuIds) {
        return products.getProducts(skuIds);
    }

    /** A referenced SKU must exist, be ACTIVE, permit the classification used (BR-98) and, for PRIMARY, have a role. */
    public void check(String context, String skuId, String classification, Map<String, ProductSpecification> specs,
                      List<String> violations) {
        ProductSpecification spec = specs.get(skuId);
        if (spec == null) {
            violations.add(context + ": SKU " + skuId + " does not exist in Product Truth");
            return;
        }
        if (!spec.active()) {
            violations.add(context + ": SKU " + skuId + " is " + spec.status() + " and cannot be referenced");
        }
        if (classification != null) {
            BomClassification c = parse(classification);
            if (c == null) {
                violations.add(context + ": unknown classification " + classification);
            } else if (!spec.permits(c)) {
                violations.add(context + ": SKU " + skuId + " is not permitted to carry classification " + c + " (BR-98)");
            } else if (c == BomClassification.PRIMARY && spec.primaryRole() == null) {
                violations.add(context + ": SKU " + skuId + " has no Product Role; Admin must assign PANEL or "
                        + "SUPPORTING_PRODUCT before PRIMARY use (G2-R5)");
            }
        } else if (!spec.installationProduct()) {
            violations.add(context + ": classification is required for SKU " + skuId);
        }
    }

    public static BomClassification parse(String classification) {
        try {
            return classification == null ? null : BomClassification.valueOf(classification);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
