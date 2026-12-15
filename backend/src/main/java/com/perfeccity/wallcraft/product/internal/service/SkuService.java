package com.perfeccity.wallcraft.product.internal.service;

import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi;
import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi.StorageOwner;
import com.perfeccity.wallcraft.product.internal.bomclassification.PermittedClassificationPolicy;
import com.perfeccity.wallcraft.product.internal.persistence.ProductCategoryRepository;
import com.perfeccity.wallcraft.product.internal.persistence.ProductFamilyRepository;
import com.perfeccity.wallcraft.product.internal.persistence.ProductProfileRepository;
import com.perfeccity.wallcraft.product.internal.persistence.ProductVariantRepository;
import com.perfeccity.wallcraft.product.internal.persistence.SkuRepository;
import com.perfeccity.wallcraft.product.internal.sku.Sku;
import com.perfeccity.wallcraft.product.internal.attributes.SkuAttributes;
import com.perfeccity.wallcraft.product.internal.sku.SkuIdentity;
import com.perfeccity.wallcraft.product.internal.sku.SkuStatus;
import com.perfeccity.wallcraft.product.internal.specifications.TechnicalSpecificationPolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/** SKU Master business rules (Product Truth, Admin authority). */
@Service
@Transactional
public class SkuService {

    private static final Pattern HEX = Pattern.compile("#[0-9A-Fa-f]{6}");

    private final SkuRepository skus;
    private final ProductFamilyRepository families;
    private final ProductCategoryRepository categories;
    private final ProductProfileRepository profiles;
    private final ProductVariantRepository variants;
    private final TechnicalSpecificationPolicy specificationPolicy;
    private final ObjectStorageApi storage;

    public SkuService(SkuRepository skus, ProductFamilyRepository families, ProductCategoryRepository categories,
                      ProductProfileRepository profiles, ProductVariantRepository variants,
                      TechnicalSpecificationPolicy specificationPolicy, ObjectStorageApi storage) {
        this.skus = skus;
        this.families = families;
        this.categories = categories;
        this.profiles = profiles;
        this.variants = variants;
        this.specificationPolicy = specificationPolicy;
        this.storage = storage;
    }

    public Sku create(SkuCommands.CreateSku command) {
        String family = SkuIdentity.normalizeCode(command.familyCode());
        String category = SkuIdentity.normalizeCode(command.categoryCode());
        String profile = SkuIdentity.normalizeCode(command.profileCode());
        String variant = SkuIdentity.normalizeCode(command.variantCode());

        List<String> violations = new ArrayList<>();
        checkMaster("Product Family", family, families.findById(Objects.requireNonNullElse(family, "")).isPresent(), violations);
        checkMaster("Product Category", category, categories.findById(Objects.requireNonNullElse(category, "")).isPresent(), violations);
        checkMaster("Product Profile", profile, profiles.findById(Objects.requireNonNullElse(profile, "")).isPresent(), violations);
        checkMaster("Product Variant", variant, variants.findById(Objects.requireNonNullElse(variant, "")).isPresent(), violations);
        violations.addAll(validateAttributes(command.attributes()));
        if (!violations.isEmpty()) {
            throw ProductProblem.rejected("SKU_INVALID", "The SKU cannot be created", violations);
        }

        String skuId = SkuIdentity.generate(family, category, profile, variant);
        if (skus.existsById(skuId)) {
            // Includes RETIRED SKUs: a skuId is never reused (BR-22, AC-20).
            throw ProductProblem.conflict("SKU_ID_EXISTS",
                    "skuId " + skuId + " already exists or was retired; a skuId is never reused");
        }
        Sku sku = new Sku(family, category, profile, variant);
        sku.updateAttributes(command.attributes());
        return skus.save(sku);
    }

    public Sku update(String skuId, SkuCommands.UpdateSku command) {
        Sku sku = get(skuId);
        if (sku.getStatus() == SkuStatus.RETIRED) {
            throw ProductProblem.conflict("SKU_RETIRED", "A retired SKU cannot be edited");
        }
        List<String> identityChanges = new ArrayList<>();
        identityChange("Product Family", sku.getFamilyCode(), command.familyCode(), identityChanges);
        identityChange("Product Category", sku.getCategoryCode(), command.categoryCode(), identityChanges);
        identityChange("Product Profile", sku.getProfileCode(), command.profileCode(), identityChanges);
        identityChange("Product Variant", sku.getVariantCode(), command.variantCode(), identityChanges);
        if (!identityChanges.isEmpty()) {
            throw ProductProblem.rejected("SKU_IDENTITY_EDIT_BLOCKED",
                    "Identity-generating attributes of an existing SKU cannot be changed (BR-87b)", identityChanges);
        }
        List<String> violations = validateAttributes(command.attributes());
        if (!violations.isEmpty()) {
            throw ProductProblem.rejected("SKU_INVALID", "The SKU cannot be saved", violations);
        }
        sku.updateAttributes(command.attributes());
        return sku;
    }

    public Sku changeStatus(String skuId, SkuStatus status) {
        Sku sku = get(skuId);
        if (status == SkuStatus.RETIRED) {
            throw ProductProblem.rejected("USE_RETIRE", "Use the delete (retire) operation", List.of());
        }
        if (sku.getStatus() == SkuStatus.RETIRED) {
            throw ProductProblem.conflict("SKU_RETIRED", "A retired SKU cannot be reactivated");
        }
        sku.changeStatus(status);
        return sku;
    }

    /** SKU deletion: the record is retained as RETIRED so the skuId is never reused (BR-22; Q-15 open). */
    public Sku retire(String skuId) {
        Sku sku = get(skuId);
        sku.changeStatus(SkuStatus.RETIRED);
        return sku;
    }

    public Sku attachImage(String skuId, byte[] content, String contentType) {
        Sku sku = get(skuId);
        if (content.length == 0 || content.length > 5 * 1024 * 1024) {
            throw ProductProblem.rejected("IMAGE_INVALID", "Image must be between 1 byte and 5 MB", List.of());
        }
        String type = contentType == null ? "application/octet-stream" : contentType.toLowerCase(Locale.ROOT);
        if (!type.startsWith("image/")) {
            throw ProductProblem.rejected("IMAGE_INVALID", "Only image files are accepted", List.of());
        }
        String key = "skus/" + sku.getSkuId() + "/image";
        storage.put(StorageOwner.PRODUCT, key, content, type);
        sku.attachImage(key);
        return sku;
    }

    @Transactional(readOnly = true)
    public Optional<byte[]> image(String skuId) {
        Sku sku = get(skuId);
        return sku.getImageKey() == null ? Optional.empty() : storage.get(StorageOwner.PRODUCT, sku.getImageKey());
    }

    @Transactional(readOnly = true)
    public Sku get(String skuId) {
        return skus.findById(skuId).orElseThrow(() -> ProductProblem.notFound("SKU " + skuId));
    }

    @Transactional(readOnly = true)
    public List<Sku> list() {
        return skus.findAllByOrderBySkuIdAsc();
    }

    private List<String> validateAttributes(SkuAttributes a) {
        List<String> v = new ArrayList<>();
        if (a == null) {
            return List.of("SKU attributes are required");
        }
        if (a.name() == null || a.name().isBlank()) {
            v.add("Name is required");
        }
        if (a.unitOfMeasure() == null || a.unitOfMeasure().isBlank()) {
            v.add("Unit of measure is required");
        }
        positive("Width (mm)", a.widthMm(), v);
        positive("Height (mm)", a.heightMm(), v);
        positive("Thickness (mm)", a.thicknessMm(), v);
        positive("Coverage (sqm)", a.coverageSqm(), v);
        if (a.colourHex() != null && !a.colourHex().isBlank() && !HEX.matcher(a.colourHex()).matches()) {
            v.add("Colour hex must look like #RRGGBB");
        }
        v.addAll(PermittedClassificationPolicy.validate(a.permittedClassifications(), a.installationProduct()));
        v.addAll(specificationPolicy.validateInput(a.technicalSpecifications()));
        return v;
    }

    private static void positive(String label, BigDecimal value, List<String> v) {
        if (value != null && value.signum() <= 0) {
            v.add(label + " must be positive");
        }
    }

    private static void checkMaster(String label, String code, boolean exists, List<String> v) {
        if (!SkuIdentity.isValidCode(code)) {
            v.add(label + " code must be 1-12 characters A-Z / 0-9");
        } else if (!exists) {
            v.add(label + " '" + code + "' is not defined in the master");
        }
    }

    private static void identityChange(String label, String current, String requested, List<String> changes) {
        if (requested != null && !requested.isBlank() && !current.equals(SkuIdentity.normalizeCode(requested))) {
            changes.add(label + " cannot change from '" + current + "' to '" + SkuIdentity.normalizeCode(requested) + "'");
        }
    }
}
