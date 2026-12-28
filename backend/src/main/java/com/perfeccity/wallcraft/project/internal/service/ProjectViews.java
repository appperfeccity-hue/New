package com.perfeccity.wallcraft.project.internal.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Read models of the Consultant workspace (Consultant Canvas, Project PDF). */
public final class ProjectViews {

    private ProjectViews() {
    }

    public record ProjectSummary(String configurationDesignId, String name, String siteName, String sourceDesignId,
                                 String sourceDesignName, String sourcePublicationReference, String actualBomState,
                                 Instant updatedAt) {
    }

    public record ProjectDetail(String configurationDesignId, String name, String siteName, String siteAddress,
                                String sourceDesignId, String sourceDesignName, String sourcePublicationReference,
                                boolean sourceStillPublished, boolean sourceReferenceBomAvailable,
                                String actualBomState, String createdBy,
                                Instant createdAt, Instant updatedAt, Instant validatedAt, String approvedBy,
                                Instant approvedAt, String protectedBy, Instant protectedAt,
                                String protectionReference, List<LayoutDetail> layouts,
                                List<AdaptationDetail> adaptations, List<BomLine> actualBom,
                                List<TpsDetail> tpsDocuments, List<String> allowedActions) {
    }

    public record LayoutDetail(long sourceLayoutId, String label, BigDecimal designWidthMm, BigDecimal designHeightMm,
                               BigDecimal actualWidthMm, BigDecimal actualHeightMm, List<ZoneDetail> zones,
                               List<WallItemDetail> wallItems) {
    }

    /** Furniture or a decor light on the wall; read-only. */
    public record WallItemDetail(long wallItemId, String skuId, BigDecimal xMm, BigDecimal yMm, boolean required,
                                 String notes) {
    }

    public record ZoneDetail(long sourceZoneId, String label, BigDecimal areaMm2, List<List<Double>> polygon,
                             List<PlacementDetail> placements) {
    }

    public record PlacementDetail(long placementId, long sourceZoneId, String designSkuId, String skuId,
                                  String classification, BigDecimal xMm, BigDecimal yMm, String notes) {
    }

    public record AdaptationDetail(long id, Long sourceLayoutId, String category, String description,
                                   Instant createdAt) {
    }

    public record BomLine(int lineNo, Long sourceLayoutId, Long sourceZoneId, String skuId, String classification,
                          BigDecimal quantity, String unit, Integer primaryAnchorLineNo, String notes) {
    }

    public record TpsDetail(String documentId, String title, String protectionReference, long sizeBytes,
                            String sha256, Instant generatedAt, String requestedBy) {
    }
}
