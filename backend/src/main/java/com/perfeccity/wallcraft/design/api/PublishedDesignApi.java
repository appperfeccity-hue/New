package com.perfeccity.wallcraft.design.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Read-only access to published Design Templates (BR-42). Unpublished or draft designs are never returned. */
public interface PublishedDesignApi {

    List<DesignReference> listPublished();

    Optional<PublishedDesign> getPublished(String designId);

    record PublishedDesign(DesignReference reference, String description, List<LayoutView> layouts) {
        public PublishedDesign {
            layouts = List.copyOf(layouts);
        }
    }

    record LayoutView(long layoutId, String label, BigDecimal widthMm, BigDecimal heightMm, List<ZoneView> zones) {
        public LayoutView {
            zones = List.copyOf(zones);
        }
    }

    /** A business Zone with its validated boundary polygon (mm, CCW, origin bottom-left). */
    record ZoneView(long zoneId, String label, int faceIndex, BigDecimal areaMm2, List<double[]> polygon,
                    List<PlacementView> placements) {
        public ZoneView {
            polygon = List.copyOf(polygon);
            placements = List.copyOf(placements);
        }
    }

    record PlacementView(long placementId, String skuId, String classification, BigDecimal xMm, BigDecimal yMm,
                         String notes) {
    }
}
