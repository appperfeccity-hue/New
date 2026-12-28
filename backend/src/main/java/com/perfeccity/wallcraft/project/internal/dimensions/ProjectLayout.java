package com.perfeccity.wallcraft.project.internal.dimensions;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/**
 * One source Layout on the customer's wall (Project Truth, BR-50). The Consultant enters the wall; the Layout follows it
 * in the published proportion and is never typed.
 */
@Entity
@Table(name = "project_layout", schema = "project")
public class ProjectLayout {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "project_layout_id")
    private Long id;

    @Column(name = "configuration_design_id", nullable = false, updatable = false)
    private String configurationDesignId;

    @Column(name = "source_layout_id", nullable = false, updatable = false)
    private Long sourceLayoutId;

    @Column(nullable = false, updatable = false)
    private String label;

    @Column(name = "design_width_mm", nullable = false, updatable = false)
    private BigDecimal designWidthMm;

    @Column(name = "design_height_mm", nullable = false, updatable = false)
    private BigDecimal designHeightMm;

    @Column(name = "actual_width_mm", nullable = false)
    private BigDecimal actualWidthMm;

    @Column(name = "actual_height_mm", nullable = false)
    private BigDecimal actualHeightMm;

    /** The customer's wall; null until entered. */
    @Column(name = "wall_width_mm")
    private BigDecimal wallWidthMm;

    @Column(name = "wall_height_mm")
    private BigDecimal wallHeightMm;

    protected ProjectLayout() {
    }

    public ProjectLayout(String configurationDesignId, Long sourceLayoutId, String label, BigDecimal designWidthMm,
                         BigDecimal designHeightMm) {
        this.configurationDesignId = configurationDesignId;
        this.sourceLayoutId = sourceLayoutId;
        this.label = label;
        this.designWidthMm = designWidthMm;
        this.designHeightMm = designHeightMm;
        this.actualWidthMm = designWidthMm;
        this.actualHeightMm = designHeightMm;
    }

    public void putOnWall(BigDecimal wallWidthMm, BigDecimal wallHeightMm, BigDecimal layoutWidthMm,
                          BigDecimal layoutHeightMm) {
        this.wallWidthMm = wallWidthMm;
        this.wallHeightMm = wallHeightMm;
        this.actualWidthMm = layoutWidthMm;
        this.actualHeightMm = layoutHeightMm;
    }

    public BigDecimal getWallWidthMm() {
        return wallWidthMm;
    }

    public BigDecimal getWallHeightMm() {
        return wallHeightMm;
    }

    public Long getId() {
        return id;
    }

    public String getConfigurationDesignId() {
        return configurationDesignId;
    }

    public Long getSourceLayoutId() {
        return sourceLayoutId;
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getDesignWidthMm() {
        return designWidthMm;
    }

    public BigDecimal getDesignHeightMm() {
        return designHeightMm;
    }

    public BigDecimal getActualWidthMm() {
        return actualWidthMm;
    }

    public BigDecimal getActualHeightMm() {
        return actualHeightMm;
    }
}
