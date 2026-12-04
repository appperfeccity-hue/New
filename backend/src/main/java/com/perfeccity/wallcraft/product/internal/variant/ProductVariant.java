package com.perfeccity.wallcraft.product.internal.variant;

import com.perfeccity.wallcraft.product.internal.persistence.MasterRecord;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Product Variant master — typically a finish / colour variant (identity-generating attribute). */
@Entity
@Table(name = "product_variant", schema = "product")
public class ProductVariant extends MasterRecord {

    protected ProductVariant() {
    }

    public ProductVariant(String code, String name, String description) {
        super(code, name, description);
    }
}
