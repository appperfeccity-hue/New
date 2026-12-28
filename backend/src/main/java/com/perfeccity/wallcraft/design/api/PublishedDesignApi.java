package com.perfeccity.wallcraft.design.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Read-only access to published Design Templates (BR-42). Drafts are never returned. */
public interface PublishedDesignApi {

    List<DesignReference> listPublished();

    Optional<PublishedDesign> getPublished(String designId);

    /**
     * The exact publication a project was created from, also after the design has been withdrawn. Empty when the
     * reference is not that of the design's retained content.
     */
    Optional<PublishedDesign> getPublication(String designId, String publicationReference);

    record PublishedDesign(DesignReference reference, String description, List<LayoutView> layouts) {
        public PublishedDesign {
            layouts = List.copyOf(layouts);
        }
    }

    /** The wall a Layout was drawn for, with the Layout's bottom-left corner on it (mm). */
    record WallView(BigDecimal widthMm, BigDecimal heightMm, BigDecimal layoutXMm, BigDecimal layoutYMm) {
    }

    /**
     * Furniture or a decor light on the wall, outside zones (BR-30). The position is the product's bottom-left corner,
     * measured from the bottom-left corner of the wall. Its size is Product Truth.
     *
     * @param required false when the Consultant may leave it out; nobody may move it in a project
     */
    record WallItemView(long wallItemId, String skuId, BigDecimal xMm, BigDecimal yMm, boolean required, String notes) {
    }

    /** Sizes a project may give a rectangular Zone (mm). */
    record ZoneLimits(BigDecimal minWidthMm, BigDecimal maxWidthMm, BigDecimal minHeightMm, BigDecimal maxHeightMm) {
    }

    /** @param wall null only for a design that is not {@link DesignReference#selectable()} */
    record LayoutView(long layoutId, String label, BigDecimal widthMm, BigDecimal heightMm, WallView wall,
                      List<ZoneView> zones, List<WallItemView> wallItems) {
        public LayoutView {
            wallItems = List.copyOf(wallItems);
            zones = List.copyOf(zones);
        }
    }

    /**
     * A business Zone with its validated boundary polygon (mm, CCW, origin bottom-left).
     *
     * @param limits null means the Zone cannot be resized
     */
    record ZoneView(long zoneId, String label, int faceIndex, BigDecimal areaMm2, List<double[]> polygon,
                    ZoneLimits limits, List<PlacementView> placements) {
        public ZoneView {
            polygon = List.copyOf(polygon);
            placements = List.copyOf(placements);
        }

        public double drawnWidthMm() {
            return extent(0);
        }

        public double drawnHeightMm() {
            return extent(1);
        }

        private double extent(int axis) {
            return polygon.stream().mapToDouble(p -> p[axis]).max().orElse(0)
                    - polygon.stream().mapToDouble(p -> p[axis]).min().orElse(0);
        }
    }

    /** @param offeredColours further SKUs a project may choose for a wall panel; the placed SKU is always available */
    record PlacementView(long placementId, String skuId, String classification, BigDecimal xMm, BigDecimal yMm,
                         String notes, List<String> offeredColours) {
        public PlacementView {
            offeredColours = List.copyOf(offeredColours);
        }
    }
}
