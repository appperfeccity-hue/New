package com.perfeccity.wallcraft.product.internal.bomclassification;

import com.perfeccity.wallcraft.product.api.ProductSpecification.BomClassification;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Product Truth owns each SKU's permitted BOM classification (OI-1.3 C3, §6.4.1). Only the product module can
 * define or change it. Installation Products are cross-cutting and need not carry a class (BR-97).
 */
public final class PermittedClassificationPolicy {

    private PermittedClassificationPolicy() {
    }

    public static List<String> validate(Set<BomClassification> permitted, boolean installationProduct) {
        List<String> violations = new ArrayList<>();
        if (permitted.isEmpty() && !installationProduct) {
            violations.add("A SKU that is not an Installation Product must permit at least one BOM classification");
        }
        return violations;
    }
}
