package com.perfeccity.wallcraft.product.internal.persistence;

import com.perfeccity.wallcraft.product.internal.category.ProductCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductCategoryRepository extends JpaRepository<ProductCategory, String> {
}
