package com.perfeccity.wallcraft.design.internal.referencebom;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * A line of the Designer-owned Reference BOM. The classification recorded here is classification <em>usage</em>
 * (§6.4.1); the SKU's permitted classification stays in Product Truth.
 */
@Entity
@Table(name = "reference_bom_line", schema = "design")
public class ReferenceBomLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "line_id")
    private Long lineId;

    @Column(name = "design_id", nullable = false, updatable = false)
    private String designId;

    @Column(name = "line_no", nullable = false)
    private int lineNo;

    @Column(name = "layout_id")
    private Long layoutId;

    @Column(name = "zone_id")
    private Long zoneId;

    @Column(name = "sku_id", nullable = false)
    private String skuId;

    private String classification;

    @Column(nullable = false)
    private BigDecimal quantity;

    @Column(nullable = false)
    private String unit;

    @Column(name = "primary_anchor_line_no")
    private Integer primaryAnchorLineNo;

    private String notes;

    protected ReferenceBomLine() {
    }

    public ReferenceBomLine(String designId, int lineNo, Long layoutId, Long zoneId, String skuId,
                            String classification, BigDecimal quantity, String unit, Integer primaryAnchorLineNo,
                            String notes) {
        this.designId = designId;
        this.lineNo = lineNo;
        this.layoutId = layoutId;
        this.zoneId = zoneId;
        this.skuId = skuId;
        this.classification = classification;
        this.quantity = quantity;
        this.unit = unit;
        this.primaryAnchorLineNo = primaryAnchorLineNo;
        this.notes = notes;
    }

    public Long getLineId() {
        return lineId;
    }

    public String getDesignId() {
        return designId;
    }

    public int getLineNo() {
        return lineNo;
    }

    public Long getLayoutId() {
        return layoutId;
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

    public BigDecimal getQuantity() {
        return quantity;
    }

    public String getUnit() {
        return unit;
    }

    public Integer getPrimaryAnchorLineNo() {
        return primaryAnchorLineNo;
    }

    public String getNotes() {
        return notes;
    }
}
