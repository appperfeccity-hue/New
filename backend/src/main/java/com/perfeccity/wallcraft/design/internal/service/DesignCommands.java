package com.perfeccity.wallcraft.design.internal.service;

import com.perfeccity.wallcraft.design.internal.geometry.GeometryInput;
import com.perfeccity.wallcraft.design.internal.template.LightingType;
import com.perfeccity.wallcraft.design.internal.template.Room;
import com.perfeccity.wallcraft.design.internal.template.WallPurpose;
import com.perfeccity.wallcraft.design.internal.template.WallType;

import java.math.BigDecimal;
import java.util.List;

/** Commands accepted by the Designer workspace. */
public final class DesignCommands {

    private DesignCommands() {
    }

    public record CreateDesign(String name, String description, WallType wallType) {
    }

    public record UpdateDesign(String name, String description) {
    }

    /** Copy of a published or withdrawn design; a missing name becomes "&lt;source name&gt; (copy)". */
    public record CopyDesign(String name) {
    }

    /** Facts of the whole design; a null stays empty until it is stated. */
    public record DescribeDesign(WallPurpose wallPurpose, Room room, LightingType lightingType) {
    }

    /** The wall the Layout was drawn for and the Layout's bottom-left corner on it. */
    public record PlaceOnWall(BigDecimal wallWidthMm, BigDecimal wallHeightMm, BigDecimal xMm, BigDecimal yMm) {
    }

    /** Furniture or a decor light on the wall. {@code required} must be stated: true = required, false = optional. */
    public record WallItemCommand(String skuId, BigDecimal xMm, BigDecimal yMm, Boolean required,
                                  boolean clearOfFittings, String notes) {
    }

    public record LimitZone(BigDecimal minWidthMm, BigDecimal maxWidthMm, BigDecimal minHeightMm,
                            BigDecimal maxHeightMm) {
    }

    public record OfferColours(List<String> skuIds) {
        public OfferColours {
            skuIds = skuIds == null ? List.of() : skuIds.stream().filter(java.util.Objects::nonNull).toList();
        }
    }

    public record ResizeLayout(BigDecimal widthMm, BigDecimal heightMm, boolean confirmReset) {
    }

    /** Designer selection of existing internal DXF dividing geometry (GR-11); no manual lines (GR-12). */
    public record ProcessGeometry(List<String> entityIds, GeometryInput.SourceUnit unit, double originX,
                                  double originY, boolean confirmReset) {
        public ProcessGeometry {
            entityIds = entityIds == null ? List.of() : List.copyOf(entityIds);
        }
    }

    public record PlacementCommand(String skuId, String classification, BigDecimal xMm, BigDecimal yMm, String notes) {
    }

    public record ReferenceBomLineCommand(int lineNo, Long layoutId, Long zoneId, String skuId, String classification,
                                          BigDecimal quantity, String unit, Integer primaryAnchorLineNo,
                                          String notes) {
    }
}
