package com.perfeccity.wallcraft.product.api;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Read-only Product Truth API. Allowed: {@code productQueryApi.getProduct(skuId)}. There is no write operation
 * here: no consumer can create or change a SKU or its permitted classification (DR-10, AC-02, AC-38).
 */
public interface ProductQueryApi {

    Optional<ProductSpecification> getProduct(String skuId);

    /** Returns the specifications found, keyed by skuId. Unknown ids are absent from the map. */
    Map<String, ProductSpecification> getProducts(Collection<String> skuIds);

    List<SkuReference> listActiveProducts();

    /** Active SKUs that Admin linked as colours of the same product, including the given SKU. Never read from codes. */
    List<ProductSpecification> findVariantsOf(String skuId);

    /** Canonical Parameter Dictionary definitions from the central registry (§13.2). Definitions only. */
    List<ParameterDefinition> parameterDefinitions();

    record ParameterDefinition(
            String code,
            String label,
            String parameterType,
            String dataType,
            String unit,
            boolean required,
            boolean nullable,
            String persistenceOwner,
            String scope) {

        public boolean derived() {
            return "derived".equals(parameterType);
        }

        public boolean control() {
            return "control".equals(parameterType);
        }
    }
}
