package com.perfeccity.wallcraft.product.internal.family;

import com.perfeccity.wallcraft.product.internal.persistence.MasterRecord;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Family master (identity-generating attribute of skuId). */
@Entity
@Table(name = "product_family", schema = "product")
public class ProductFamily extends MasterRecord {

    protected ProductFamily() {
    }

    public ProductFamily(String code, String name, String description) {
        super(code, name, description);
    }
}
