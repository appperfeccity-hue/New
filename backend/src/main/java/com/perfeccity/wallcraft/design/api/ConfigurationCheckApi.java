package com.perfeccity.wallcraft.design.api;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Checks a project's own values against the published design they come from (contract 3; owner approval C6 of 2026-12-28
 * for this use of the Project to Design dependency). Design stores nothing it receives and never reads from Project. The
 * answer is pass, or the reasons why not. It never returns a corrected size, position or quantity.
 */
public interface ConfigurationCheckApi {

    Result check(Request request);

    /**
     * @param furnitureChecked the Consultant confirmed that the included furniture does not block lights or trims at the
     *                         sizes in this request
     */
    record Request(String designId, String publicationReference, String wallPurpose, String wallType,
                   List<LayoutValues> layouts, boolean furnitureChecked) {
        public Request {
            layouts = List.copyOf(layouts);
        }
    }

    /**
     * @param wallWidthMm       null while the customer's wall has not been entered
     * @param colours           chosen SKU per source placement; a placement that is not named keeps its designed SKU
     * @param includedWallItems source ids of the furniture and decor lights that stay in the project
     */
    record LayoutValues(long layoutId, BigDecimal wallWidthMm, BigDecimal wallHeightMm, BigDecimal layoutWidthMm,
                        BigDecimal layoutHeightMm, List<ZoneSize> zones, Map<Long, String> colours,
                        Set<Long> includedWallItems) {
        public LayoutValues {
            zones = List.copyOf(zones);
            colours = Map.copyOf(colours);
            includedWallItems = Set.copyOf(includedWallItems);
        }
    }

    /** Size of a rectangular Zone in the project. */
    record ZoneSize(long zoneId, BigDecimal widthMm, BigDecimal heightMm) {
    }

    record Result(List<Finding> findings) {
        public Result {
            findings = List.copyOf(findings);
        }

        public boolean passed() {
            return findings.isEmpty();
        }
    }

    record Finding(String code, String message, Resolution resolution) {
    }

    /** Who can resolve a finding. OPEN_DECISION: blocked until the owner decides the rule. */
    enum Resolution {
        CONSULTANT, DESIGNER, ADMIN, OPEN_DECISION
    }
}
