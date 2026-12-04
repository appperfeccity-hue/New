package com.perfeccity.wallcraft.bomcalculation.api;

import java.math.BigDecimal;
import java.util.List;

/**
 * Result returned to the requesting authority only. It never mutates an authoritative BOM.
 */
public record BomCalculationResult(String bomLabel, List<SkuTotal> totals, List<Violation> violations) {

    public BomCalculationResult {
        totals = List.copyOf(totals);
        violations = List.copyOf(violations);
    }

    public boolean valid() {
        return violations.isEmpty();
    }

    public record SkuTotal(String skuId, String unit, BigDecimal quantity, int lineCount) {
    }

    /** Level at which a combination rule was checked (BR-101). */
    public enum Level {
        LINE, ZONE, LAYOUT, BOM
    }

    public record Violation(String rule, Level level, String scopeRef, String lineRef, String message) {
    }

    /** Reference BOM vs Actual BOM variance report. */
    public record VarianceReport(String referenceLabel, String actualLabel, List<VarianceLine> lines) {
        public VarianceReport {
            lines = List.copyOf(lines);
        }
    }

    public enum VarianceStatus {
        MATCH, INCREASED, DECREASED, ADDED, REMOVED
    }

    public record VarianceLine(String skuId, String unit, BigDecimal referenceQuantity, BigDecimal actualQuantity,
                               BigDecimal delta, BigDecimal deltaPercent, VarianceStatus status) {
    }
}
