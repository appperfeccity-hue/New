package com.perfeccity.wallcraft.product.internal.service;

import com.perfeccity.wallcraft.product.api.ProductQueryApi;
import com.perfeccity.wallcraft.product.api.ProductSpecification;
import com.perfeccity.wallcraft.product.api.SkuReference;
import com.perfeccity.wallcraft.product.internal.parameters.ParameterRegistry;
import com.perfeccity.wallcraft.product.internal.persistence.SkuRepository;
import com.perfeccity.wallcraft.product.internal.sku.Sku;
import com.perfeccity.wallcraft.product.internal.sku.SkuStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/** Read-only implementation of the Product public API. Returns immutable DTOs, never entities (TR-51, TR-52). */
@Service
@Transactional(readOnly = true)
public class ProductQueryService implements ProductQueryApi {

    private final SkuRepository skus;
    private final ParameterRegistry registry;

    public ProductQueryService(SkuRepository skus, ParameterRegistry registry) {
        this.skus = skus;
        this.registry = registry;
    }

    @Override
    public Optional<ProductSpecification> getProduct(String skuId) {
        return skuId == null ? Optional.empty() : skus.findById(skuId).map(this::toSpecification);
    }

    @Override
    public Map<String, ProductSpecification> getProducts(Collection<String> skuIds) {
        Map<String, ProductSpecification> out = new LinkedHashMap<>();
        skus.findAllById(skuIds).forEach(s -> out.put(s.getSkuId(), toSpecification(s)));
        return out;
    }

    @Override
    public List<SkuReference> listActiveProducts() {
        return skus.findByStatusOrderBySkuIdAsc(SkuStatus.ACTIVE).stream()
                .map(s -> new SkuReference(s.getSkuId(), s.getName(), s.getStatus().name()))
                .toList();
    }

    @Override
    public List<ProductSpecification> findVariantsOf(String skuId) {
        return skus.findById(skuId)
                .map(s -> s.getColourOfSkuId() == null ? s : skus.findById(s.getColourOfSkuId()).orElseThrow())
                .map(main -> Stream.concat(Stream.of(main),
                        skus.findByColourOfSkuIdOrderBySkuIdAsc(main.getSkuId()).stream()))
                .orElse(Stream.empty())
                .filter(s -> s.getStatus() == SkuStatus.ACTIVE)
                .map(this::toSpecification)
                .toList();
    }

    @Override
    public List<ParameterDefinition> parameterDefinitions() {
        return registry.all();
    }

    public ProductSpecification toSpecification(Sku s) {
        return new ProductSpecification(s.getSkuId(), s.getFamilyCode(), s.getCategoryCode(), s.getProfileCode(),
                s.getVariantCode(), s.getName(), s.getDescription(), s.getStatus().name(), s.getWidthMm(),
                s.getHeightMm(), s.getThicknessMm(), s.getCoverageSqm(), s.getUnitOfMeasure(), s.getFinishCode(),
                s.getColourName(), s.getColourHex(), s.getMaterial(), s.isInstallationProduct(),
                s.getPermittedClassifications(),
                s.getTechnicalSpecifications(), s.getPrimaryRole(), s.getColourOfSkuId(), s.getClearance(),
                s.getOptionLighting());
    }
}
