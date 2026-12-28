package com.perfeccity.wallcraft.project.internal.service;

import com.perfeccity.wallcraft.design.api.ConfigurationCheckApi;
import com.perfeccity.wallcraft.design.api.PublishedDesignApi;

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

    /**
     * @param findings what still stops validation and approval, on the values as they are now; null once the Actual BOM is
     *                 approved
     */
    public record ProjectDetail(String configurationDesignId, String name, String siteName, String siteAddress,
                                String sourceDesignId, String sourceDesignName, String sourcePublicationReference,
                                boolean sourceStillPublished, boolean sourceReferenceBomAvailable,
                                String actualBomState, String createdBy,
                                Instant createdAt, Instant updatedAt, Instant validatedAt, String approvedBy,
                                Instant approvedAt, String approvalReference, String protectedBy,
                                Instant protectedAt, Boolean acceptanceAndPaymentConfirmed,
                                String protectionReference, String wallPurpose, String wallType,
                                boolean furnitureChecked, List<ConfigurationCheckApi.Finding> findings,
                                List<LayoutDetail> layouts,
                                List<AdaptationDetail> adaptations, List<BomLine> actualBom,
                                List<TpsDetail> tpsDocuments, List<String> allowedActions) {
    }

    public record LayoutDetail(long sourceLayoutId, String label, BigDecimal designWidthMm, BigDecimal designHeightMm,
                               BigDecimal actualWidthMm, BigDecimal actualHeightMm, BigDecimal wallWidthMm,
                               BigDecimal wallHeightMm, PublishedDesignApi.WallView publishedWall,
                               List<ZoneDetail> zones,
                               List<WallItemDetail> wallItems) {
    }

    /** Furniture or a decor light on the wall; read-only. */
    public record WallItemDetail(long wallItemId, String skuId, BigDecimal xMm, BigDecimal yMm, boolean required,
                                 boolean included, String notes) {
    }

    public record ZoneDetail(long sourceZoneId, String label, BigDecimal areaMm2, List<List<Double>> polygon,
                             BigDecimal widthMm, BigDecimal heightMm, PublishedDesignApi.ZoneLimits limits,
                             List<PlacementDetail> placements) {
    }

    public record PlacementDetail(long placementId, long sourceZoneId, String designSkuId, String skuId,
                                  String classification, BigDecimal xMm, BigDecimal yMm, String notes,
                                  String chosenSkuId, List<String> offeredColours) {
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
