package com.perfeccity.wallcraft.project.internal.placement;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * Project copy of a Designer-authored placement. It is created once, at instantiation, from the published design and
 * is read-only afterwards: the Consultant configures the actual customer environment without modifying the
 * Designer-authored placement (OWN-1, owner instruction 2026-12-07). No mutator exists, and every column is
 * non-updatable. The Zone (and therefore the topology) is fixed by the source design (BR-52).
 */
@Entity
@Table(name = "project_placement", schema = "project")
public class ProjectPlacement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "project_placement_id")
    private Long id;

    @Column(name = "configuration_design_id", nullable = false, updatable = false)
    private String configurationDesignId;

    @Column(name = "source_placement_id", nullable = false, updatable = false)
    private Long sourcePlacementId;

    @Column(name = "source_layout_id", nullable = false, updatable = false)
    private Long sourceLayoutId;

    @Column(name = "source_zone_id", nullable = false, updatable = false)
    private Long sourceZoneId;

    @Column(name = "design_sku_id", nullable = false, updatable = false)
    private String designSkuId;

    @Column(name = "sku_id", nullable = false, updatable = false)
    private String skuId;

    @Column(nullable = false, updatable = false)
    private String classification;

    @Column(name = "x_mm", updatable = false)
    private BigDecimal xMm;

    @Column(name = "y_mm", updatable = false)
    private BigDecimal yMm;

    @Column(updatable = false)
    private String notes;

    protected ProjectPlacement() {
    }

    public ProjectPlacement(String configurationDesignId, Long sourcePlacementId, Long sourceLayoutId,
                            Long sourceZoneId, String designSkuId, String classification, BigDecimal xMm,
                            BigDecimal yMm, String notes) {
        this.configurationDesignId = configurationDesignId;
        this.sourcePlacementId = sourcePlacementId;
        this.sourceLayoutId = sourceLayoutId;
        this.sourceZoneId = sourceZoneId;
        this.designSkuId = designSkuId;
        this.skuId = designSkuId;
        this.classification = classification;
        this.xMm = xMm;
        this.yMm = yMm;
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public String getConfigurationDesignId() {
        return configurationDesignId;
    }

    public Long getSourcePlacementId() {
        return sourcePlacementId;
    }

    public Long getSourceLayoutId() {
        return sourceLayoutId;
    }

    public Long getSourceZoneId() {
        return sourceZoneId;
    }

    public String getDesignSkuId() {
        return designSkuId;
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
