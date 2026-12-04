package com.perfeccity.wallcraft.product.internal.persistence;

import com.perfeccity.wallcraft.product.internal.variant.ProductVariant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, String> {
}
