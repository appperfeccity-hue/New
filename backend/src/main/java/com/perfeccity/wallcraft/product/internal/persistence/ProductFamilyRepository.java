package com.perfeccity.wallcraft.product.internal.persistence;

import com.perfeccity.wallcraft.product.internal.family.ProductFamily;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductFamilyRepository extends JpaRepository<ProductFamily, String> {
}
