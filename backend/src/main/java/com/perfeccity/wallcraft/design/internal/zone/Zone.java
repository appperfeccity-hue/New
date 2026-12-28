package com.perfeccity.wallcraft.design.internal.zone;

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
 * Business Zone associated one-to-one with a bounded DCEL Face (GR-13, GR-14). The Face is geometry; the Zone is
 * Design Truth (GR-01).
 */
@Entity
@Table(name = "zone", schema = "design")
public class Zone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "zone_id")
    private Long zoneId;

    @Column(name = "layout_id", nullable = false, updatable = false)
    private Long layoutId;

    @Column(name = "face_index", nullable = false, updatable = false)
    private int faceIndex;

    @Column(nullable = false)
    private String label;

    @Column(name = "area_mm2", nullable = false)
    private BigDecimal areaMm2;

    @Column(name = "centroid_x", nullable = false)
    private BigDecimal centroidX;

    @Column(name = "centroid_y", nullable = false)
    private BigDecimal centroidY;

    /** Boundary polygon [[x, y], …] in mm, counter-clockwise. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private List<List<Double>> polygon;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "adjacent_faces", columnDefinition = "jsonb", nullable = false)
    private List<Integer> adjacentFaces;

    /** Sizes a project may give this Zone. All four or none; only for a rectangular Zone. */
    @Column(name = "min_width_mm")
    private BigDecimal minWidthMm;

    @Column(name = "max_width_mm")
    private BigDecimal maxWidthMm;

    @Column(name = "min_height_mm")
    private BigDecimal minHeightMm;

    @Column(name = "max_height_mm")
    private BigDecimal maxHeightMm;

    protected Zone() {
    }

    public Zone(Long layoutId, int faceIndex, String label, BigDecimal areaMm2, BigDecimal centroidX,
                BigDecimal centroidY, List<List<Double>> polygon, List<Integer> adjacentFaces) {
        this.layoutId = layoutId;
        this.faceIndex = faceIndex;
        this.label = label;
        this.areaMm2 = areaMm2;
        this.centroidX = centroidX;
        this.centroidY = centroidY;
        this.polygon = List.copyOf(polygon);
        this.adjacentFaces = List.copyOf(adjacentFaces);
    }

    /** The same Zone for the matching Layout of another design. */
    public Zone copyFor(Long newLayoutId) {
        Zone copy = new Zone(newLayoutId, faceIndex, label, areaMm2, centroidX, centroidY, polygon, adjacentFaces);
        copy.limit(minWidthMm, maxWidthMm, minHeightMm, maxHeightMm);
        return copy;
    }

    public void limit(BigDecimal minWidthMm, BigDecimal maxWidthMm, BigDecimal minHeightMm, BigDecimal maxHeightMm) {
        this.minWidthMm = minWidthMm;
        this.maxWidthMm = maxWidthMm;
        this.minHeightMm = minHeightMm;
        this.maxHeightMm = maxHeightMm;
    }

    public boolean limited() {
        return minWidthMm != null;
    }

    public double drawnWidthMm() {
        return extent(0);
    }

    public double drawnHeightMm() {
        return extent(1);
    }

    /** An axis-aligned rectangle fills its bounding box; extra points on a straight side do not matter. */
    public boolean rectangular() {
        double box = drawnWidthMm() * drawnHeightMm();
        double twice = 0;
        for (int i = 0, j = polygon.size() - 1; i < polygon.size(); j = i++) {
            twice += polygon.get(j).get(0) * polygon.get(i).get(1) - polygon.get(i).get(0) * polygon.get(j).get(1);
        }
        return box > 0 && Math.abs(Math.abs(twice) / 2 - box) <= box * 1e-6;
    }

    private double extent(int axis) {
        double min = polygon.stream().mapToDouble(p -> p.get(axis)).min().orElse(0);
        double max = polygon.stream().mapToDouble(p -> p.get(axis)).max().orElse(0);
        return max - min;
    }

    public BigDecimal getMinWidthMm() {
        return minWidthMm;
    }

    public BigDecimal getMaxWidthMm() {
        return maxWidthMm;
    }

    public BigDecimal getMinHeightMm() {
        return minHeightMm;
    }

    public BigDecimal getMaxHeightMm() {
        return maxHeightMm;
    }

    public Long getZoneId() {
        return zoneId;
    }

    public Long getLayoutId() {
        return layoutId;
    }

    public int getFaceIndex() {
        return faceIndex;
    }

    public String getLabel() {
        return label;
    }

    public BigDecimal getAreaMm2() {
        return areaMm2;
    }

    public BigDecimal getCentroidX() {
        return centroidX;
    }

    public BigDecimal getCentroidY() {
        return centroidY;
    }

    public List<List<Double>> getPolygon() {
        return polygon;
    }

    public List<Integer> getAdjacentFaces() {
        return adjacentFaces;
    }
}
