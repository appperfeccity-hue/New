package com.perfeccity.wallcraft.design.internal.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Read models of the Designer workspace (Designer Canvas, Design Library — Designer). */
public final class DesignViews {

    private DesignViews() {
    }

    public record DesignSummary(String designId, String name, String wallType, String status,
                                String publicationReference, Instant publishedAt, Instant updatedAt, int layouts,
                                int zones) {
    }

    public record DesignDetail(String designId, String name, String description, String wallType, String status,
                               String publicationReference, int publicationCount, Instant publishedAt,
                               Instant updatedAt, List<LayoutDetail> layouts, List<BomLine> referenceBom,
                               List<String> publicationBlockers) {
    }

    public record LayoutDetail(long layoutId, String label, BigDecimal widthMm, BigDecimal heightMm,
                               String geometryStatus, String dxfFileName, Map<String, Object> geometryInput,
                               Map<String, Object> geometryStats, List<String> geometryWarnings,
                               Instant geometryProcessedAt, List<ZoneDetail> zones) {
    }

    public record ZoneDetail(long zoneId, String label, int faceIndex, BigDecimal areaMm2, BigDecimal centroidX,
                             BigDecimal centroidY, List<List<Double>> polygon, List<Integer> adjacentFaces,
                             List<PlacementDetail> placements) {
    }

    public record PlacementDetail(long placementId, long zoneId, String skuId, String classification, BigDecimal xMm,
                                  BigDecimal yMm, String notes) {
    }

    public record BomLine(int lineNo, Long layoutId, Long zoneId, String skuId, String classification,
                          BigDecimal quantity, String unit, Integer primaryAnchorLineNo, String notes) {
    }
}
