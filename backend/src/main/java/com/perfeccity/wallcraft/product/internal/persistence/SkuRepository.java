package com.perfeccity.wallcraft.product.internal.persistence;

import com.perfeccity.wallcraft.product.internal.sku.Sku;
import com.perfeccity.wallcraft.product.internal.sku.SkuStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface SkuRepository extends JpaRepository<Sku, String> {

    List<Sku> findAllByOrderBySkuIdAsc();

    List<Sku> findByStatusOrderBySkuIdAsc(SkuStatus status);

    /** SKUs that Admin linked as colours of the given main SKU. */
    List<Sku> findByColourOfSkuIdOrderBySkuIdAsc(String mainSkuId);

    /**
     * Loads SKUs with their row locks, in skuId order. An Admin edit and a Design publication both start here, so a
     * role change and a role lock on the same SKU cannot interleave (AB-01).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sku s where s.skuId in :skuIds order by s.skuId")
    List<Sku> findAllForUpdate(@Param("skuIds") Collection<String> skuIds);
}
