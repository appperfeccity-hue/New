package com.perfeccity.wallcraft.design.internal.service;

import com.perfeccity.wallcraft.design.api.PublishedDesignApi;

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
                               Instant updatedAt, String wallPurpose, String room, String lightingType,
                               List<LayoutDetail> layouts, List<BomLine> referenceBom,
                               List<String> publicationBlockers) {
    }

    public record LayoutDetail(long layoutId, String label, BigDecimal widthMm, BigDecimal heightMm,
                               String geometryStatus, String dxfFileName, Map<String, Object> geometryInput,
                               Map<String, Object> geometryStats, List<String> geometryWarnings,
                               Instant geometryProcessedAt, PublishedDesignApi.WallView wall, List<ZoneDetail> zones,
                               List<WallItemDetail> wallItems) {
    }

    public record ZoneDetail(long zoneId, String label, int faceIndex, BigDecimal areaMm2, BigDecimal centroidX,
                             BigDecimal centroidY, List<List<Double>> polygon, List<Integer> adjacentFaces,
                             boolean rectangular, double drawnWidthMm, double drawnHeightMm,
                             PublishedDesignApi.ZoneLimits limits, List<PlacementDetail> placements) {
    }

    public record WallItemDetail(long wallItemId, String skuId, BigDecimal xMm, BigDecimal yMm, boolean required,
                                 boolean clearOfFittings, String notes) {
    }

    public record PlacementDetail(long placementId, long zoneId, String skuId, String classification, BigDecimal xMm,
                                  BigDecimal yMm, String notes, List<String> offeredColours) {
    }

    public record BomLine(int lineNo, Long layoutId, Long zoneId, String skuId, String classification,
                          BigDecimal quantity, String unit, Integer primaryAnchorLineNo, String notes) {
    }
}
