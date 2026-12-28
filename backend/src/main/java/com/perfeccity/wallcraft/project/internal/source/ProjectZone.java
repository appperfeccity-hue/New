package com.perfeccity.wallcraft.project.internal.source;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.util.List;

/**
 * Read-only snapshot of a source Zone as published (consumed through {@code design :: api}). It is not
 * authoritative Zone data: the Consultant cannot create or modify the Designer-owned zone topology (BR-52), and
 * the snapshot is never written back. Only the size this Zone has in the project is Project Truth.
 */
@Entity
@Table(name = "project_zone", schema = "project")
public class ProjectZone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "project_zone_id")
    private Long id;

    @Column(name = "configuration_design_id", nullable = false, updatable = false)
    private String configurationDesignId;

    @Column(name = "source_layout_id", nullable = false, updatable = false)
    private Long sourceLayoutId;

    @Column(name = "source_zone_id", nullable = false, updatable = false)
    private Long sourceZoneId;

    @Column(nullable = false, updatable = false)
    private String label;

    @Column(name = "area_mm2", nullable = false, updatable = false)
    private BigDecimal areaMm2;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false, updatable = false)
    private List<List<Double>> polygon;

    /** Size in this project; null until the wall is entered, and for a Zone that is not rectangular. */
    @Column(name = "width_mm")
    private BigDecimal widthMm;

    @Column(name = "height_mm")
    private BigDecimal heightMm;

    protected ProjectZone() {
    }

    public ProjectZone(String configurationDesignId, Long sourceLayoutId, Long sourceZoneId, String label,
                       BigDecimal areaMm2, List<List<Double>> polygon) {
        this.configurationDesignId = configurationDesignId;
        this.sourceLayoutId = sourceLayoutId;
        this.sourceZoneId = sourceZoneId;
        this.label = label;
        this.areaMm2 = areaMm2;
        this.polygon = List.copyOf(polygon);
    }

    public void resize(BigDecimal widthMm, BigDecimal heightMm) {
        this.widthMm = widthMm;
        this.heightMm = heightMm;
    }

    public BigDecimal getWidthMm() {
        return widthMm;
    }

    public BigDecimal getHeightMm() {
        return heightMm;
    }

    /** Area in the project: its own size, or the published area for a Zone that cannot be resized. */
    public BigDecimal projectAreaMm2() {
        return widthMm == null ? areaMm2 : widthMm.multiply(heightMm);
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

    public Long getSourceZoneId() {
        return sourceZoneId;
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getAreaMm2() {
        return areaMm2;
    }

    public List<List<Double>> getPolygon() {
        return polygon;
    }
}
