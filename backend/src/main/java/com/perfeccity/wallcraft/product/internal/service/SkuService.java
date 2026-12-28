package com.perfeccity.wallcraft.product.internal.service;

import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi;
import com.perfeccity.wallcraft.infrastructure.api.ObjectStorageApi.StorageOwner;
import com.perfeccity.wallcraft.product.internal.bomclassification.PermittedClassificationPolicy;
import com.perfeccity.wallcraft.product.internal.persistence.ProductCategoryRepository;
import com.perfeccity.wallcraft.product.internal.persistence.ProductFamilyRepository;
import com.perfeccity.wallcraft.product.internal.persistence.ProductProfileRepository;
import com.perfeccity.wallcraft.product.internal.persistence.ProductVariantRepository;
import com.perfeccity.wallcraft.product.internal.persistence.SkuRepository;
import com.perfeccity.wallcraft.product.internal.persistence.SkuRoleLockRepository;
import com.perfeccity.wallcraft.product.api.ProductClearance;
import com.perfeccity.wallcraft.product.api.ProductSpecification.BomClassification;
import com.perfeccity.wallcraft.product.internal.sku.ColourLinkPolicy;
import com.perfeccity.wallcraft.product.internal.sku.Sku;
import com.perfeccity.wallcraft.product.internal.sku.SkuRoleLock;
import com.perfeccity.wallcraft.product.internal.attributes.SkuAttributes;
import com.perfeccity.wallcraft.product.internal.sku.SkuIdentity;
import com.perfeccity.wallcraft.product.internal.sku.SkuStatus;
import com.perfeccity.wallcraft.product.internal.specifications.TechnicalSpecificationPolicy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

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
    private final SkuRoleLockRepository roleLocks;

    public SkuService(SkuRepository skus, ProductFamilyRepository families, ProductCategoryRepository categories,
                      ProductProfileRepository profiles, ProductVariantRepository variants,
                      TechnicalSpecificationPolicy specificationPolicy, ObjectStorageApi storage,
                      SkuRoleLockRepository roleLocks) {
        this.skus = skus;
        this.families = families;
        this.categories = categories;
        this.profiles = profiles;
        this.variants = variants;
        this.specificationPolicy = specificationPolicy;
        this.storage = storage;
        this.roleLocks = roleLocks;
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
        List<String> linkViolations = validateColourLink(skuId, family, null, command.attributes());
        if (!linkViolations.isEmpty()) {
            throw ProductProblem.rejected("SKU_INVALID", "The SKU cannot be created", linkViolations);
        }
        Sku sku = new Sku(family, category, profile, variant);
        sku.updateAttributes(command.attributes());
        return skus.save(sku);
    }

    public Sku update(String skuId, SkuCommands.UpdateSku command) {
        // Row lock: serializes with a publication that is locking this SKU's role (AB-01 §3.6).
        Sku sku = skus.findAllForUpdate(List.of(skuId)).stream().findFirst()
                .orElseThrow(() -> ProductProblem.notFound("SKU " + skuId));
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
        if (violations.isEmpty()) {
            checkRoleLock(sku, command.attributes());
            if (command.attributes().permittedClassifications().contains(BomClassification.PRIMARY)
                    && !sku.getPermittedClassifications().contains(BomClassification.PRIMARY)
                    && command.attributes().primaryRole() == null) {
                violations.add("Adding PRIMARY to an existing SKU needs a Product Role in the same change (G2-R5b)");
            }
            violations.addAll(validateColourLink(skuId, sku.getFamilyCode(), sku.getColourOfSkuId(),
                    command.attributes()));
        }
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

    /** SKU ids whose role is locked by a published design. */
    @Transactional(readOnly = true)
    public Set<String> lockedRoles(Collection<String> skuIds) {
        return roleLocks.findAllById(skuIds).stream().map(SkuRoleLock::getSkuId).collect(Collectors.toSet());
    }

    /** G2-R5 / G2-R5b: after a published design uses the SKU, neither its role nor its PRIMARY permission changes. */
    private void checkRoleLock(Sku sku, SkuAttributes a) {
        roleLocks.findById(sku.getSkuId()).ifPresent(lock -> {
            if (a.primaryRole() != lock.getLockedRole()
                    || !a.permittedClassifications().contains(BomClassification.PRIMARY)) {
                throw ProductProblem.conflict("PRODUCT_ROLE_LOCKED", "SKU " + sku.getSkuId()
                        + " is used in a published design, so its Product Role (" + lock.getLockedRole()
                        + ") and PRIMARY permission cannot change");
            }
        });
    }

    /**
     * A colour link is an explicit Admin statement and points at the product's main SKU, one level deep. While linked,
     * the SKUs must stay the same product; to change such a fact, remove the link first.
     */
    private List<String> validateColourLink(String skuId, String familyCode, String currentLink, SkuAttributes a) {
        List<String> v = new ArrayList<>();
        List<Sku> colours = skus.findByColourOfSkuIdOrderBySkuIdAsc(skuId);
        colours.forEach(c -> v.addAll(ColourLinkPolicy.differences(familyCode, a, c)));
        String mainId = a.colourOfSkuId();
        if (mainId == null) {
            return v;
        }
        if (mainId.equals(skuId)) {
            return List.of("A SKU cannot be a colour of itself");
        }
        if (!colours.isEmpty()) {
            v.add("Other SKUs are linked as colours of this SKU, so it is the main SKU and cannot be linked itself");
        }
        Sku main = skus.findById(mainId).orElse(null);
        if (main == null) {
            v.add("Colour link: SKU " + mainId + " does not exist");
            return v;
        }
        if (main.getColourOfSkuId() != null) {
            v.add("Colour link: " + mainId + " is itself a colour of " + main.getColourOfSkuId() + "; link to that SKU");
            return v;
        }
        if (main.getStatus() == SkuStatus.RETIRED && !mainId.equals(currentLink)) {
            v.add("Colour link: SKU " + mainId + " is retired");
        }
        v.addAll(ColourLinkPolicy.differences(familyCode, a, main));
        skus.findByColourOfSkuIdOrderBySkuIdAsc(mainId).stream().filter(c -> !c.getSkuId().equals(skuId))
                .filter(c -> a.colourName() != null && c.getColourName() != null
                        && a.colourName().trim().equalsIgnoreCase(c.getColourName().trim()))
                .forEach(c -> v.add("Colour '" + a.colourName().trim() + "' is already used by " + c.getSkuId()));
        return v;
    }

    private static List<String> validateClearance(ProductClearance c) {
        List<BigDecimal> sides = c == null ? List.of()
                : Stream.of(c.leftMm(), c.rightMm(), c.aboveMm(), c.belowMm(), c.frontMm()).filter(Objects::nonNull).toList();
        if (c == null || (!c.required() && sides.isEmpty())) {
            return List.of();
        }
        if (!c.required()) {
            return List.of("Clearance is recorded as not needed, so no clearance size may be given");
        }
        if (sides.size() < 5) {
            return List.of("Clearance needs all five sizes: left, right, above, below and front (enter 0 where none is needed)");
        }
        if (sides.stream().anyMatch(s -> s.signum() < 0)) {
            return List.of("Clearance sizes cannot be negative");
        }
        return sides.stream().allMatch(s -> s.signum() == 0)
                ? List.of("All clearance sizes are 0; record the clearance as not needed instead") : List.of();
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
        if (a.primaryRole() != null && !a.permittedClassifications().contains(BomClassification.PRIMARY)) {
            v.add("A Product Role applies only to a SKU permitted as PRIMARY; remove the role (G2-R2)");
        }
        if (a.optionLighting() != null && !a.permittedClassifications().contains(BomClassification.OPTION)) {
            v.add("The lighting statement applies only to a SKU permitted as OPTION; remove it");
        }
        v.addAll(validateClearance(a.clearance()));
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
