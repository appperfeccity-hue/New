package com.perfeccity.wallcraft.project.internal.tpsassociation;

import com.perfeccity.wallcraft.product.api.ProductSpecification;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Product details printed in the TPS, copied once when the Actual BOM is protected (contract 4). A later product edit does
 * not reach it. Product Truth stays the owner of the product; this is a record of what was protected.
 */
@Entity
@Table(name = "protected_product", schema = "project")
public class ProtectedProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "protected_product_id")
    private Long id;

    @Column(name = "configuration_design_id", nullable = false, updatable = false)
    private String configurationDesignId;

    @Column(name = "sku_id", nullable = false, updatable = false)
    private String skuId;

    @Column(nullable = false, updatable = false)
    private String name;

    @Column(name = "width_mm", updatable = false)
    private BigDecimal widthMm;

    @Column(name = "height_mm", updatable = false)
    private BigDecimal heightMm;

    @Column(name = "thickness_mm", updatable = false)
    private BigDecimal thicknessMm;

    @Column(updatable = false)
    private String material;

    @Column(name = "colour_name", updatable = false)
    private String colourName;

    @Column(name = "finish_code", updatable = false)
    private String finishCode;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "technical_specifications", nullable = false, updatable = false)
    private Map<String, String> technicalSpecifications;

    protected ProtectedProduct() {
    }

    public ProtectedProduct(String configurationDesignId, ProductSpecification s) {
        this.configurationDesignId = configurationDesignId;
        this.skuId = s.skuId();
        this.name = s.name();
        this.widthMm = s.widthMm();
        this.heightMm = s.heightMm();
        this.thicknessMm = s.thicknessMm();
        this.material = s.material();
        this.colourName = s.colourName();
        this.finishCode = s.finishCode();
        this.technicalSpecifications = s.technicalSpecifications();
    }

    public String getSkuId() {
        return skuId;
    }

    public String getName() {
        return name;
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

    public String getMaterial() {
        return material;
    }

    public String getColourName() {
        return colourName;
    }

    public String getFinishCode() {
        return finishCode;
    }

    public Map<String, String> getTechnicalSpecifications() {
        return technicalSpecifications;
    }
}
