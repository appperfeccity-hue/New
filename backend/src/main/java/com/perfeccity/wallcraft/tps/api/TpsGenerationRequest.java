package com.perfeccity.wallcraft.tps.api;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Immutable TPS Generation Request DTO supplied by the Project module after it verified that the Actual BOM is
 * protected (S2 §8.3, BR-60). The contract deliberately has no field for prices, labour, freight, discounts,
 * margins, GST or payment details (BR-63).
 */
public record TpsGenerationRequest(
        String configurationDesignId,
        String projectName,
        String siteName,
        String siteAddress,
        String sourceDesignId,
        String sourceDesignName,
        String sourcePublicationReference,
        String approvedBy,
        Instant approvedAt,
        String protectionReference,
        Instant protectedAt,
        List<LayoutSpec> layouts,
        List<PlacementSpec> placements,
        List<BomLineSpec> protectedBom,
        List<String> siteAdaptations,
        List<ProductSpec> products) {

    public TpsGenerationRequest {
        layouts = List.copyOf(layouts);
        placements = List.copyOf(placements);
        protectedBom = List.copyOf(protectedBom);
        siteAdaptations = List.copyOf(siteAdaptations);
        products = List.copyOf(products);
    }

    /** Approved project configuration of one wall Layout; zone polygons are in design millimetres. */
    public record LayoutSpec(String label, BigDecimal designWidthMm, BigDecimal designHeightMm,
                             BigDecimal actualWidthMm, BigDecimal actualHeightMm, List<ZoneSpec> zones) {
        public LayoutSpec {
            zones = List.copyOf(zones);
        }
    }

    public record ZoneSpec(String label, BigDecimal areaMm2, List<double[]> polygon) {
        public ZoneSpec {
            polygon = List.copyOf(polygon);
        }
    }

    /** Actual placement information. */
    public record PlacementSpec(String layoutLabel, String zoneLabel, String skuId, String productName,
                                String classification, String finish, BigDecimal xMm, BigDecimal yMm, String notes) {
    }

    /** One line of the protected Actual BOM snapshot. */
    public record BomLineSpec(int lineNo, String skuId, String description, String classification,
                              BigDecimal quantity, String unit, Integer primaryAnchorLineNo, String layoutLabel,
                              String zoneLabel, String notes) {
    }

    /** Technical product data for the SKUs used (from Product Truth, via the Project module). */
    public record ProductSpec(String skuId, String name, String dimensions, String material, String finish,
                              String installationMethod, String otherSpecifications) {
    }
}
