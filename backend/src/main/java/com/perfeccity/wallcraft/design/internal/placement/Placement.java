package com.perfeccity.wallcraft.design.internal.placement;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

/** Placement of a panel, trim, connector or OPTION product. Belongs to one Zone (BR-30) and references one SKU (BR-34). Not a geometric parent. */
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

    /** Further colours of the placed wall panel that a project may choose; the placed colour is always available. */
    @ElementCollection
    @CollectionTable(name = "placement_colour", schema = "design", joinColumns = @JoinColumn(name = "placement_id"))
    @Column(name = "sku_id")
    private Set<String> offeredColours = new TreeSet<>();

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

    public void offerColours(Collection<String> skuIds) {
        offeredColours.clear();
        offeredColours.addAll(skuIds);
    }

    public Set<String> getOfferedColours() {
        return new TreeSet<>(offeredColours);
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
