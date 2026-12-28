package com.perfeccity.wallcraft.product.internal.sku;

import com.perfeccity.wallcraft.product.api.OptionLighting;
import com.perfeccity.wallcraft.product.api.ProductClearance;
import com.perfeccity.wallcraft.product.api.ProductRole;
import com.perfeccity.wallcraft.product.api.ProductSpecification.BomClassification;
import com.perfeccity.wallcraft.product.internal.attributes.SkuAttributes;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Authoritative SKU Product Master record. The identity-generating attributes (family, category, profile,
 * variant) are immutable after creation: there are no setters for them, so no code path can mutate an existing
 * skuId (BR-87a, BR-87b).
 */
@Entity
@Table(name = "sku", schema = "product")
public class Sku {

    @Id
    @Column(name = "sku_id")
    private String skuId;

    @Column(name = "family_code", nullable = false, updatable = false)
    private String familyCode;

    @Column(name = "category_code", nullable = false, updatable = false)
    private String categoryCode;

    @Column(name = "profile_code", nullable = false, updatable = false)
    private String profileCode;

    @Column(name = "variant_code", nullable = false, updatable = false)
    private String variantCode;

    @Column(nullable = false)
    private String name;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SkuStatus status = SkuStatus.ACTIVE;

    @Column(name = "width_mm")
    private BigDecimal widthMm;

    @Column(name = "height_mm")
    private BigDecimal heightMm;

    @Column(name = "thickness_mm")
    private BigDecimal thicknessMm;

    @Column(name = "coverage_sqm")
    private BigDecimal coverageSqm;

    @Column(name = "unit_of_measure", nullable = false)
    private String unitOfMeasure;

    @Column(name = "finish_code")
    private String finishCode;

    @Column(name = "colour_name")
    private String colourName;

    @Column(name = "colour_hex")
    private String colourHex;

    private String material;

    @Column(name = "installation_product", nullable = false)
    private boolean installationProduct;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "sku_permitted_classification", schema = "product",
            joinColumns = @JoinColumn(name = "sku_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "classification")
    private Set<BomClassification> permittedClassifications = new LinkedHashSet<>();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "technical_specifications", columnDefinition = "jsonb", nullable = false)
    private Map<String, String> technicalSpecifications = new HashMap<>();

    /** Role in PRIMARY use (G2-R1 to G2-R5b); assigned by Admin only. */
    @Enumerated(EnumType.STRING)
    @Column(name = "primary_role")
    private ProductRole primaryRole;

    /** Main SKU this one is a colour of; an explicit Admin link. */
    @Column(name = "colour_of_sku_id")
    private String colourOfSkuId;

    /** Null = not recorded, false = not needed, true = all five sides stated. */
    @Column(name = "clearance_required")
    private Boolean clearanceRequired;

    @Column(name = "clearance_left_mm")
    private BigDecimal clearanceLeftMm;

    @Column(name = "clearance_right_mm")
    private BigDecimal clearanceRightMm;

    @Column(name = "clearance_above_mm")
    private BigDecimal clearanceAboveMm;

    @Column(name = "clearance_below_mm")
    private BigDecimal clearanceBelowMm;

    @Column(name = "clearance_front_mm")
    private BigDecimal clearanceFrontMm;

    /** Null = not recorded. */
    @Enumerated(EnumType.STRING)
    @Column(name = "option_lighting")
    private OptionLighting optionLighting;

    @Column(name = "image_key")
    private String imageKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Sku() {
    }

    public Sku(String familyCode, String categoryCode, String profileCode, String variantCode) {
        this.familyCode = familyCode;
        this.categoryCode = categoryCode;
        this.profileCode = profileCode;
        this.variantCode = variantCode;
        this.skuId = SkuIdentity.generate(familyCode, categoryCode, profileCode, variantCode);
        this.createdAt = Instant.now();
        this.updatedAt = createdAt;
    }

    /** Updates ordinary (non-identity) attributes. skuId is unchanged (BR-23). */
    public void updateAttributes(SkuAttributes a) {
        this.name = a.name();
        this.description = a.description();
        this.widthMm = a.widthMm();
        this.heightMm = a.heightMm();
        this.thicknessMm = a.thicknessMm();
        this.coverageSqm = a.coverageSqm();
        this.unitOfMeasure = a.unitOfMeasure();
        this.finishCode = a.finishCode();
        this.colourName = a.colourName();
        this.colourHex = a.colourHex();
        this.material = a.material();
        this.installationProduct = a.installationProduct();
        this.permittedClassifications = a.permittedClassifications().isEmpty()
                ? new LinkedHashSet<>()
                : new LinkedHashSet<>(EnumSet.copyOf(a.permittedClassifications()));
        this.technicalSpecifications = new HashMap<>(a.technicalSpecifications());
        this.primaryRole = a.primaryRole();
        this.colourOfSkuId = a.colourOfSkuId();
        this.optionLighting = a.optionLighting();
        ProductClearance c = a.clearance();
        this.clearanceRequired = c == null ? null : c.required();
        this.clearanceLeftMm = c == null ? null : c.leftMm();
        this.clearanceRightMm = c == null ? null : c.rightMm();
        this.clearanceAboveMm = c == null ? null : c.aboveMm();
        this.clearanceBelowMm = c == null ? null : c.belowMm();
        this.clearanceFrontMm = c == null ? null : c.frontMm();
        this.updatedAt = Instant.now();
    }

    /** Activation status change. skuId is unchanged (BR-24). */
    public void changeStatus(SkuStatus newStatus) {
        this.status = newStatus;
        this.updatedAt = Instant.now();
    }

    public void attachImage(String key) {
        this.imageKey = key;
        this.updatedAt = Instant.now();
    }

    public String getSkuId() {
        return skuId;
    }

    public String getFamilyCode() {
        return familyCode;
    }

    public String getCategoryCode() {
        return categoryCode;
    }

    public String getProfileCode() {
        return profileCode;
    }

    public String getVariantCode() {
        return variantCode;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public SkuStatus getStatus() {
        return status;
    }

    public BigDecimal getWidthMm() {
        return widthMm;
    }

    public BigDecimal getHeightMm() {
        return heightMm;
    }

    public BigDecimal getThicknessMm() {
        return thicknessMm;
    }

    public BigDecimal getCoverageSqm() {
        return coverageSqm;
    }

    public String getUnitOfMeasure() {
        return unitOfMeasure;
    }

    public String getFinishCode() {
        return finishCode;
    }

    public String getColourName() {
        return colourName;
    }

    public String getColourHex() {
        return colourHex;
    }

    public String getMaterial() {
        return material;
    }

    public boolean isInstallationProduct() {
        return installationProduct;
    }

    public Set<BomClassification> getPermittedClassifications() {
        return permittedClassifications;
    }

    public Map<String, String> getTechnicalSpecifications() {
        return technicalSpecifications;
    }

    public ProductRole getPrimaryRole() {
        return primaryRole;
    }

    public String getColourOfSkuId() {
        return colourOfSkuId;
    }

    public ProductClearance getClearance() {
        return clearanceRequired == null ? null : new ProductClearance(clearanceRequired, clearanceLeftMm,
                clearanceRightMm, clearanceAboveMm, clearanceBelowMm, clearanceFrontMm);
    }

    public OptionLighting getOptionLighting() {
        return optionLighting;
    }

    public String getImageKey() {
        return imageKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
