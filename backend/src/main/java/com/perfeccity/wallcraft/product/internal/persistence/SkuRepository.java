package com.perfeccity.wallcraft.product.internal.persistence;

import com.perfeccity.wallcraft.product.internal.sku.Sku;
import com.perfeccity.wallcraft.product.internal.sku.SkuStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SkuRepository extends JpaRepository<Sku, String> {

    List<Sku> findAllByOrderBySkuIdAsc();

    List<Sku> findByStatusOrderBySkuIdAsc(SkuStatus status);

    List<Sku> findByFamilyCodeAndCategoryCodeAndProfileCodeAndStatusOrderBySkuIdAsc(
            String familyCode, String categoryCode, String profileCode, SkuStatus status);
}
