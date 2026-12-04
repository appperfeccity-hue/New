package com.perfeccity.wallcraft.project.internal.finishes;

import com.perfeccity.wallcraft.product.api.ProductSpecification;
import com.perfeccity.wallcraft.product.api.ProductSpecification.BomClassification;

import java.util.ArrayList;
import java.util.List;

/**
 * Permitted finish and variant selection: the Consultant may replace a placed SKU only by an ACTIVE SKU that shares
 * its Product Family, Category and Profile (i.e. differs in Variant / finish) and permits the placement's
 * classification. Finish definitions remain Product Truth (§4.4).
 */
public final class VariantSelectionPolicy {

    private VariantSelectionPolicy() {
    }

    public static List<String> check(ProductSpecification designSku, ProductSpecification selected,
                                     String classification) {
        List<String> v = new ArrayList<>();
        if (selected == null) {
            v.add("Selected SKU does not exist in Product Truth");
            return v;
        }
        if (!selected.active()) {
            v.add("Selected SKU " + selected.skuId() + " is not active");
        }
        if (designSku != null && !designSku.sameProfileAs(selected)) {
            v.add("Selected SKU " + selected.skuId() + " is not a finish / variant of " + designSku.skuId()
                    + " (family, category and profile must match)");
        }
        if (!selected.permits(BomClassification.valueOf(classification))) {
            v.add("Selected SKU " + selected.skuId() + " is not permitted to carry classification " + classification);
        }
        return v;
    }
}
