package com.perfeccity.wallcraft.project.internal.service;

import com.perfeccity.wallcraft.project.internal.adaptations.SiteAdaptation;

import java.math.BigDecimal;
import java.util.List;

/** Commands accepted by the Consultant workspace. */
public final class ProjectCommands {

    private ProjectCommands() {
    }

    public record CreateProject(String designId, String name, String siteName, String siteAddress,
                                String wallPurpose, String wallType, boolean copyReferenceBom) {
    }

    /** Purpose and shape of the customer's wall. */
    public record StateWall(String wallPurpose, String wallType) {
    }

    /** Size of the customer's wall behind one Layout. The Layout size follows from it and is never typed. */
    public record EnterWall(BigDecimal wallWidthMm, BigDecimal wallHeightMm) {
    }

    /** New sizes of every rectangular Zone of one Layout. */
    public record ResizeZones(List<ZoneSize> zones) {
        public ResizeZones {
            zones = zones == null ? List.of() : zones.stream().filter(java.util.Objects::nonNull).toList();
        }
    }

    public record ZoneSize(long zoneId, BigDecimal widthMm, BigDecimal heightMm) {
    }

    /** {@code skuId} null returns to the designed colour. */
    public record ChooseColour(String skuId) {
    }

    public record IncludeItem(boolean included) {
    }

    public record CheckFurniture(boolean checked) {
    }

    /**
     * What the person who protects the BOM states.
     *
     * @param approvalReference the reference on the quotation that the customer accepted
     */
    public record ProtectBom(String approvalReference, boolean quotationAccepted, boolean paymentVerified) {
    }

    public record UpdateProject(String name, String siteName, String siteAddress) {
    }

    public record AddAdaptation(Long sourceLayoutId, SiteAdaptation.Category category, String description) {
    }

    public record ActualBomLineCommand(int lineNo, Long sourceLayoutId, Long sourceZoneId, String skuId,
                                       String classification, BigDecimal quantity, String unit,
                                       Integer primaryAnchorLineNo, String notes) {
    }
}
