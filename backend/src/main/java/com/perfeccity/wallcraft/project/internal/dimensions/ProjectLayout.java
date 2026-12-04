package com.perfeccity.wallcraft.project.internal.dimensions;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** Actual site dimensions of one source Layout (Project Truth, BR-50). */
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

    public void setActualDimensions(BigDecimal width, BigDecimal height) {
        this.actualWidthMm = width;
        this.actualHeightMm = height;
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
