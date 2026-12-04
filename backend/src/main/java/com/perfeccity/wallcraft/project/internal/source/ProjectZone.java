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
 * the snapshot is never written back.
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
