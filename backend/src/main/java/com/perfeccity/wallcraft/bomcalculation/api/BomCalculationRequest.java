package com.perfeccity.wallcraft.bomcalculation.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

/**
 * Immutable input supplied by the calling authority (Design for the Reference BOM, Project for the Actual BOM).
 * Quantities are explicit inputs; permitted classifications are supplied by the caller from Product Truth.
 */
public record BomCalculationRequest(String bomLabel, List<Line> lines) {

    /** BOM classes as consumed by the capability (classification usage). Installation Products are not a class. */
    public enum Classification {
        PRIMARY, OPTION, ADD_ON
    }

    public BomCalculationRequest {
        lines = List.copyOf(lines);
    }

    /**
     * One BOM line.
     *
     * @param lineRef          caller's line reference (unique within the request)
     * @param classification   classification usage; may be null only for an Installation Product
     * @param layoutRef        wall Layout the line belongs to (nullable for whole-BOM-only lines)
     * @param zoneRef          Zone the line belongs to (nullable)
     * @param primaryAnchorRef lineRef of the owning Primary item (BR-96); never a SKU or BOM identity
     */
    public record Line(
            String lineRef,
            String skuId,
            Classification classification,
            boolean installationProduct,
            Set<Classification> permittedClassifications,
            BigDecimal quantity,
            String unit,
            String layoutRef,
            String zoneRef,
            String primaryAnchorRef) {

        public Line {
            permittedClassifications = permittedClassifications == null ? Set.of() : Set.copyOf(permittedClassifications);
        }
    }
}
