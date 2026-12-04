package com.perfeccity.wallcraft.project.internal.actualbom;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** A line of the Consultant-owned Actual BOM (§6.5). Quantities are explicit inputs, never derived from geometry. */
@Entity
@Table(name = "actual_bom_line", schema = "project")
public class ActualBomLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "line_id")
    private Long id;

    @Column(name = "configuration_design_id", nullable = false, updatable = false)
    private String configurationDesignId;

    @Column(name = "line_no", nullable = false)
    private int lineNo;

    @Column(name = "source_layout_id")
    private Long sourceLayoutId;

    @Column(name = "source_zone_id")
    private Long sourceZoneId;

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

    protected ActualBomLine() {
    }

    public ActualBomLine(String configurationDesignId, int lineNo, Long sourceLayoutId, Long sourceZoneId,
                         String skuId, String classification, BigDecimal quantity, String unit,
                         Integer primaryAnchorLineNo, String notes) {
        this.configurationDesignId = configurationDesignId;
        this.lineNo = lineNo;
        this.sourceLayoutId = sourceLayoutId;
        this.sourceZoneId = sourceZoneId;
        this.skuId = skuId;
        this.classification = classification;
        this.quantity = quantity;
        this.unit = unit;
        this.primaryAnchorLineNo = primaryAnchorLineNo;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public String getConfigurationDesignId() {
        return configurationDesignId;
    }

    public int getLineNo() {
        return lineNo;
    }

    public Long getSourceLayoutId() {
        return sourceLayoutId;
    }

    public Long getSourceZoneId() {
        return sourceZoneId;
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
