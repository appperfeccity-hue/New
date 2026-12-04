package com.perfeccity.wallcraft.design.internal.placement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** Product placement. Belongs to a Zone (BR-30) and references one SKU (BR-34). Not a geometric parent. */
@Entity
@Table(name = "placement", schema = "design")
public class Placement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "placement_id")
    private Long placementId;

    @Column(name = "zone_id", nullable = false, updatable = false)
    private Long zoneId;

    @Column(name = "sku_id", nullable = false)
    private String skuId;

    @Column(nullable = false)
    private String classification;

    @Column(name = "x_mm")
    private BigDecimal xMm;

    @Column(name = "y_mm")
    private BigDecimal yMm;

    private String notes;

    protected Placement() {
    }

    public Placement(Long zoneId, String skuId, String classification, BigDecimal xMm, BigDecimal yMm, String notes) {
        this.zoneId = zoneId;
        update(skuId, classification, xMm, yMm, notes);
    }

    public void update(String skuId, String classification, BigDecimal xMm, BigDecimal yMm, String notes) {
        this.skuId = skuId;
        this.classification = classification;
        this.xMm = xMm;
        this.yMm = yMm;
        this.notes = notes;
    }

    public Long getPlacementId() {
        return placementId;
    }

    public Long getZoneId() {
        return zoneId;
    }

    public String getSkuId() {
        return skuId;
    }

    public String getClassification() {
        return classification;
    }

    public BigDecimal getXMm() {
        return xMm;
    }

    public BigDecimal getYMm() {
        return yMm;
    }

    public String getNotes() {
        return notes;
    }
}
