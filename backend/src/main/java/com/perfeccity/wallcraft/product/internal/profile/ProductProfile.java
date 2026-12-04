package com.perfeccity.wallcraft.product.internal.profile;

import com.perfeccity.wallcraft.product.internal.persistence.MasterRecord;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/** Profile master (identity-generating attribute of skuId). */
@Entity
@Table(name = "product_profile", schema = "product")
public class ProductProfile extends MasterRecord {

    protected ProductProfile() {
    }

    public ProductProfile(String code, String name, String description) {
        super(code, name, description);
    }
}
