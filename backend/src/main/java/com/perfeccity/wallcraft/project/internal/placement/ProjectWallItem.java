package com.perfeccity.wallcraft.project.internal.placement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Project copy of furniture or a decor light that the Designer placed on the wall. Created once from the published
 * design and read-only afterwards, like {@link ProjectPlacement} (OWN-1). Leaving out an optional item is step 4.
 */
@Entity
@Table(name = "project_wall_item", schema = "project")
public class ProjectWallItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "project_wall_item_id")
    private Long id;

    @Column(name = "configuration_design_id", nullable = false, updatable = false)
    private String configurationDesignId;

    @Column(name = "source_wall_item_id", nullable = false, updatable = false)
    private Long sourceWallItemId;

    @Column(name = "source_layout_id", nullable = false, updatable = false)
    private Long sourceLayoutId;

    @Column(name = "sku_id", nullable = false, updatable = false)
    private String skuId;

    @Column(name = "x_mm", nullable = false, updatable = false)
    private BigDecimal xMm;

    @Column(name = "y_mm", nullable = false, updatable = false)
    private BigDecimal yMm;

    @Column(nullable = false, updatable = false)
    private boolean required;

    @Column(updatable = false)
    private String notes;

    protected ProjectWallItem() {
    }

    public ProjectWallItem(String configurationDesignId, Long sourceWallItemId, Long sourceLayoutId, String skuId,
                           BigDecimal xMm, BigDecimal yMm, boolean required, String notes) {
        this.configurationDesignId = configurationDesignId;
        this.sourceWallItemId = sourceWallItemId;
        this.sourceLayoutId = sourceLayoutId;
        this.skuId = skuId;
        this.xMm = xMm;
        this.yMm = yMm;
        this.required = required;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public Long getSourceLayoutId() {
        return sourceLayoutId;
    }

    public String getSkuId() {
        return skuId;
    }

    public BigDecimal getXMm() {
        return xMm;
    }

    public BigDecimal getYMm() {
        return yMm;
    }

    public boolean isRequired() {
        return required;
    }

    public String getNotes() {
        return notes;
    }
}
