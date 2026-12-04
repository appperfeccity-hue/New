package com.perfeccity.wallcraft.project.internal.service;

import com.perfeccity.wallcraft.project.internal.adaptations.SiteAdaptation;

import java.math.BigDecimal;

/** Commands accepted by the Consultant workspace. */
public final class ProjectCommands {

    private ProjectCommands() {
    }

    public record CreateProject(String designId, String name, String siteName, String siteAddress,
                                boolean copyReferenceBom) {
    }

    public record UpdateProject(String name, String siteName, String siteAddress) {
    }

    public record ActualDimensions(BigDecimal actualWidthMm, BigDecimal actualHeightMm) {
    }

    public record ConfigurePlacement(String skuId, BigDecimal xMm, BigDecimal yMm, String notes) {
    }

    public record AddAdaptation(Long sourceLayoutId, SiteAdaptation.Category category, String description) {
    }

    public record ActualBomLineCommand(int lineNo, Long sourceLayoutId, Long sourceZoneId, String skuId,
                                       String classification, BigDecimal quantity, String unit,
                                       Integer primaryAnchorLineNo, String notes) {
    }
}
