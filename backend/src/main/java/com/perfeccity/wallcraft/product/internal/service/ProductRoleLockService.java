package com.perfeccity.wallcraft.product.internal.service;

import com.perfeccity.wallcraft.product.api.ProductRole;
import com.perfeccity.wallcraft.product.api.ProductRoleLockApi;
import com.perfeccity.wallcraft.product.api.ProductSpecification.BomClassification;
import com.perfeccity.wallcraft.product.internal.persistence.SkuRepository;
import com.perfeccity.wallcraft.product.internal.persistence.SkuRoleLockRepository;
import com.perfeccity.wallcraft.product.internal.sku.Sku;
import com.perfeccity.wallcraft.product.internal.sku.SkuRoleLock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Takes Product Role locks inside the publication transaction: both commit, or neither does (AB-01 §3.5). */
@Service
public class ProductRoleLockService implements ProductRoleLockApi {

    private final SkuRepository skus;
    private final SkuRoleLockRepository locks;

    public ProductRoleLockService(SkuRepository skus, SkuRoleLockRepository locks) {
        this.skus = skus;
        this.locks = locks;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Map<String, ProductRole> lockForPublication(Collection<String> skuIds) {
        TreeSet<String> ids = new TreeSet<>(skuIds);
        if (ids.isEmpty()) {
            return Map.of();
        }
        Map<String, Sku> found = skus.findAllForUpdate(ids).stream()
                .collect(Collectors.toMap(Sku::getSkuId, Function.identity()));
        List<String> reasons = new ArrayList<>();
        Map<String, ProductRole> roles = new TreeMap<>();
        for (String id : ids) {
            Sku sku = found.get(id);
            if (sku == null) {
                reasons.add("SKU " + id + " does not exist in Product Truth");
            } else if (!sku.getPermittedClassifications().contains(BomClassification.PRIMARY)) {
                reasons.add("SKU " + id + " is not permitted to carry classification PRIMARY (BR-98)");
            } else if (sku.getPrimaryRole() == null) {
                reasons.add("SKU " + id + " has no Product Role; Admin must assign PANEL or SUPPORTING_PRODUCT");
            } else {
                roles.put(id, sku.getPrimaryRole());
            }
        }
        if (!reasons.isEmpty()) {
            throw new RoleLockRejected(reasons);
        }
        List<String> locked = locks.findAllById(ids).stream().map(SkuRoleLock::getSkuId).toList();
        roles.forEach((id, role) -> {
            if (!locked.contains(id)) {
                locks.save(new SkuRoleLock(id, role));
            }
        });
        return Map.copyOf(roles);
    }
}
