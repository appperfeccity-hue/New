package com.perfeccity.wallcraft.design.internal.layout;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Rectangular Layout (design area) of one wall face. Origin bottom-left, millimetres (GR-02 to GR-04). */
@Entity
@Table(name = "layout", schema = "design")
public class Layout {

    public static final String GEOMETRY_NONE = "NONE";
    public static final String GEOMETRY_VALIDATED = "VALIDATED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "layout_id")
    private Long layoutId;

    @Column(name = "design_id", nullable = false, updatable = false)
    private String designId;

    @Column(nullable = false, updatable = false)
    private String label;

    @Column(nullable = false)
    private int position;

    @Column(name = "width_mm", nullable = false)
    private BigDecimal widthMm;

    @Column(name = "height_mm", nullable = false)
    private BigDecimal heightMm;

    /** The wall this Layout was drawn for, and the Layout's bottom-left corner on it. All four or none. */
    @Column(name = "wall_width_mm")
    private BigDecimal wallWidthMm;

    @Column(name = "wall_height_mm")
    private BigDecimal wallHeightMm;

    @Column(name = "wall_x_mm")
    private BigDecimal wallXMm;

    @Column(name = "wall_y_mm")
    private BigDecimal wallYMm;

    @Column(name = "dxf_storage_key")
    private String dxfStorageKey;

    @Column(name = "dxf_file_name")
    private String dxfFileName;

    @Column(name = "geometry_status", nullable = false)
    private String geometryStatus = GEOMETRY_NONE;

    @Column(name = "geometry_fingerprint")
    private String geometryFingerprint;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "geometry_input", columnDefinition = "jsonb")
    private Map<String, Object> geometryInput;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "geometry_stats", columnDefinition = "jsonb")
    private Map<String, Object> geometryStats;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "geometry_warnings", columnDefinition = "jsonb")
    private List<String> geometryWarnings;

    @Column(name = "geometry_processed_at")
    private Instant geometryProcessedAt;

    protected Layout() {
    }

    public Layout(String designId, String label, int position, BigDecimal widthMm, BigDecimal heightMm) {
        this.designId = designId;
        this.label = label;
        this.position = position;
        this.widthMm = widthMm;
        this.heightMm = heightMm;
    }

    /** The same Layout and validated geometry for another design. The DXF is attached separately by the caller. */
    public Layout copyFor(String newDesignId) {
        Layout copy = new Layout(newDesignId, label, position, widthMm, heightMm);
        copy.placeOnWall(wallWidthMm, wallHeightMm, wallXMm, wallYMm);
        copy.geometryStatus = geometryStatus;
        copy.geometryFingerprint = geometryFingerprint;
        copy.geometryInput = geometryInput == null ? null : new LinkedHashMap<>(geometryInput);
        copy.geometryStats = geometryStats == null ? null : new LinkedHashMap<>(geometryStats);
        copy.geometryWarnings = geometryWarnings == null ? null : new ArrayList<>(geometryWarnings);
        copy.geometryProcessedAt = geometryProcessedAt;
        return copy;
    }

    public void placeOnWall(BigDecimal wallWidthMm, BigDecimal wallHeightMm, BigDecimal xMm, BigDecimal yMm) {
        this.wallWidthMm = wallWidthMm;
        this.wallHeightMm = wallHeightMm;
        this.wallXMm = xMm;
        this.wallYMm = yMm;
    }

    public boolean onWall() {
        return wallWidthMm != null;
    }

    public void resize(BigDecimal widthMm, BigDecimal heightMm) {
        this.widthMm = widthMm;
        this.heightMm = heightMm;
        clearGeometry();
    }

    public void attachDxf(String storageKey, String fileName) {
        this.dxfStorageKey = storageKey;
        this.dxfFileName = fileName;
    }

    public void recordValidatedGeometry(String fingerprint, Map<String, Object> input, Map<String, Object> stats,
                                        List<String> warnings) {
        this.geometryStatus = GEOMETRY_VALIDATED;
        this.geometryFingerprint = fingerprint;
        this.geometryInput = input;
        this.geometryStats = stats;
        this.geometryWarnings = List.copyOf(warnings);
        this.geometryProcessedAt = Instant.now();
    }

    public void clearGeometry() {
        this.geometryStatus = GEOMETRY_NONE;
        this.geometryFingerprint = null;
        this.geometryInput = null;
        this.geometryStats = null;
        this.geometryWarnings = null;
        this.geometryProcessedAt = null;
    }

    public boolean geometryValidated() {
        return GEOMETRY_VALIDATED.equals(geometryStatus);
    }

    public Long getLayoutId() {
        return layoutId;
    }

    public String getDesignId() {
        return designId;
    }

    public String getLabel() {
        return label;
    }

    public int getPosition() {
        return position;
    }

    public BigDecimal getWidthMm() {
        return widthMm;
    }

    public BigDecimal getHeightMm() {
        return heightMm;
    }

    public BigDecimal getWallWidthMm() {
        return wallWidthMm;
    }

    public BigDecimal getWallHeightMm() {
        return wallHeightMm;
    }

    public BigDecimal getWallXMm() {
        return wallXMm;
    }

    public BigDecimal getWallYMm() {
        return wallYMm;
    }

    public String getDxfStorageKey() {
        return dxfStorageKey;
    }

    public String getDxfFileName() {
        return dxfFileName;
    }

    public String getGeometryStatus() {
        return geometryStatus;
    }

    public String getGeometryFingerprint() {
        return geometryFingerprint;
    }

    public Map<String, Object> getGeometryInput() {
        return geometryInput;
    }

    public Map<String, Object> getGeometryStats() {
        return geometryStats;
    }

    public List<String> getGeometryWarnings() {
        return geometryWarnings;
    }

    public Instant getGeometryProcessedAt() {
        return geometryProcessedAt;
    }
}
