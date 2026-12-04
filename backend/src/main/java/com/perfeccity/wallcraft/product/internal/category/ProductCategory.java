package com.perfeccity.wallcraft.product.internal.category;

import com.perfeccity.wallcraft.product.internal.persistence.MasterRecord;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Category master (identity-generating attribute of skuId). */
@Entity
@Table(name = "product_category", schema = "product")
public class ProductCategory extends MasterRecord {

    protected ProductCategory() {
    }

    public ProductCategory(String code, String name, String description) {
        super(code, name, description);
    }
}
