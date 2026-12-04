package com.perfeccity.wallcraft.product.internal.service;

import com.perfeccity.wallcraft.product.internal.category.ProductCategory;
import com.perfeccity.wallcraft.product.internal.family.ProductFamily;
import com.perfeccity.wallcraft.product.internal.persistence.MasterRecord;
import com.perfeccity.wallcraft.product.internal.persistence.ProductCategoryRepository;
import com.perfeccity.wallcraft.product.internal.persistence.ProductFamilyRepository;
import com.perfeccity.wallcraft.product.internal.persistence.ProductProfileRepository;
import com.perfeccity.wallcraft.product.internal.persistence.ProductVariantRepository;
import com.perfeccity.wallcraft.product.internal.profile.ProductProfile;
import com.perfeccity.wallcraft.product.internal.sku.SkuIdentity;
import com.perfeccity.wallcraft.product.internal.variant.ProductVariant;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Product Family, Category, Profile and Variant masters (Admin authority). */
@Service
@Transactional
public class MasterDataService {

    public enum MasterType { FAMILIES, CATEGORIES, PROFILES, VARIANTS }

    private final ProductFamilyRepository families;
    private final ProductCategoryRepository categories;
    private final ProductProfileRepository profiles;
    private final ProductVariantRepository variants;

    public MasterDataService(ProductFamilyRepository families, ProductCategoryRepository categories,
                             ProductProfileRepository profiles, ProductVariantRepository variants) {
        this.families = families;
        this.categories = categories;
        this.profiles = profiles;
        this.variants = variants;
    }

    @Transactional(readOnly = true)
    public List<? extends MasterRecord> list(MasterType type) {
        return repository(type).findAll(Sort.by("code"));
    }

    public MasterRecord create(MasterType type, String code, String name, String description) {
        String normalized = SkuIdentity.normalizeCode(code);
        if (!SkuIdentity.isValidCode(normalized)) {
            throw ProductProblem.rejected("MASTER_INVALID", "Code must be 1-12 characters A-Z / 0-9", List.of());
        }
        if (name == null || name.isBlank()) {
            throw ProductProblem.rejected("MASTER_INVALID", "Name is required", List.of());
        }
        if (repository(type).existsById(normalized)) {
            throw ProductProblem.conflict("MASTER_EXISTS", "Code " + normalized + " already exists");
        }
        return switch (type) {
            case FAMILIES -> families.save(new ProductFamily(normalized, name, description));
            case CATEGORIES -> categories.save(new ProductCategory(normalized, name, description));
            case PROFILES -> profiles.save(new ProductProfile(normalized, name, description));
            case VARIANTS -> variants.save(new ProductVariant(normalized, name, description));
        };
    }

    public MasterRecord update(MasterType type, String code, String name, String description, boolean active) {
        MasterRecord record = repository(type).findById(code)
                .orElseThrow(() -> ProductProblem.notFound(type + " " + code));
        if (name == null || name.isBlank()) {
            throw ProductProblem.rejected("MASTER_INVALID", "Name is required", List.of());
        }
        record.update(name, description, active);
        return record;
    }

    @SuppressWarnings("unchecked")
    private JpaRepository<MasterRecord, String> repository(MasterType type) {
        return (JpaRepository<MasterRecord, String>) (JpaRepository<?, String>) switch (type) {
            case FAMILIES -> families;
            case CATEGORIES -> categories;
            case PROFILES -> profiles;
            case VARIANTS -> variants;
        };
    }
}
