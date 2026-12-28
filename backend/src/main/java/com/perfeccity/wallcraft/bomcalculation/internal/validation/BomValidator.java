package com.perfeccity.wallcraft.bomcalculation.internal.validation;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest.Classification;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest.Line;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest.ProductRole;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult.Level;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationResult.Violation;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * BOM validation operations. Pure function of the request; reports violations only.
 *
 * <ul>
 *   <li>BR-98: a line's classification must be one the SKU is permitted to carry.</li>
 *   <li>BR-97: Installation Products are not a fourth class; they may omit a classification.</li>
 *   <li>BR-100/BR-101: valid combinations P, P+O, P+A, P+O+A at Zone, Layout and whole-BOM level.</li>
 *   <li>BR-96: OPTION lines carry the PrimaryAnchorID of their owning PRIMARY; ADD-ON lines are not forced to.</li>
 *   <li>OD-C12: a PRIMARY line has a Product Truth role. A SUPPORTING_PRODUCT line is anchored to a PANEL line in the
 *       same Zone; a PANEL line carries no anchor.</li>
 *   <li>BR-90: at most one PANEL line per Zone. BR-91: at most 3 distinct PANEL SKUs per wall Layout.</li>
 * </ul>
 */
@Component
public class BomValidator {

    public static final int MAX_PRIMARY_SKUS_PER_LAYOUT = 3;

    public List<Violation> validate(BomCalculationRequest request) {
        List<Violation> v = new ArrayList<>();
        List<Line> lines = request.lines();
        Map<String, Line> byRef = new HashMap<>();
        Set<String> duplicateRefs = new HashSet<>();
        for (Line line : lines) {
            if (line.lineRef() == null || byRef.putIfAbsent(line.lineRef(), line) != null) {
                duplicateRefs.add(String.valueOf(line.lineRef()));
            }
        }
        duplicateRefs.forEach(ref -> v.add(new Violation("LINE_REF_UNIQUE", Level.LINE, null, ref,
                "Line reference " + ref + " is missing or not unique")));

        for (Line line : lines) {
            validateLine(line, byRef, v);
        }

        // BR-100 / BR-101 — combination checks at every level.
        checkCombination(lines, Level.BOM, l -> "BOM", v);
        checkCombination(lines.stream().filter(l -> l.layoutRef() != null).toList(), Level.LAYOUT, Line::layoutRef, v);
        checkCombination(lines.stream().filter(l -> l.zoneRef() != null).toList(), Level.ZONE,
                l -> l.layoutRef() + "/" + l.zoneRef(), v);

        // BR-90 / BR-91 — Primary SKU counts.
        checkPrimaryCounts(request, v);
        return v;
    }

    private void validateLine(Line line, Map<String, Line> byRef, List<Violation> v) {
        String ref = line.lineRef();
        if (line.skuId() == null || line.skuId().isBlank()) {
            v.add(new Violation("SKU_REQUIRED", Level.LINE, null, ref, "Line has no skuId"));
        }
        if (line.quantity() == null || line.quantity().signum() <= 0) {
            v.add(new Violation("QUANTITY_EXPLICIT_POSITIVE", Level.LINE, null, ref,
                    "Quantity must be an explicit positive input"));
        }
        if (line.unit() == null || line.unit().isBlank()) {
            v.add(new Violation("UNIT_REQUIRED", Level.LINE, null, ref, "Unit is required"));
        }
        if (line.zoneRef() != null && line.layoutRef() == null) {
            v.add(new Violation("ZONE_REQUIRES_LAYOUT", Level.LINE, null, ref, "A Zone line must name its Layout"));
        }
        if (line.classification() == null) {
            if (!line.installationProduct()) {
                v.add(new Violation("CLASSIFICATION_REQUIRED", Level.LINE, null, ref,
                        "Classification is required (only Installation Products may omit it)"));
            }
        } else if (!line.permittedClassifications().contains(line.classification())) {
            v.add(new Violation("CLASSIFICATION_NOT_PERMITTED", Level.LINE, null, ref,
                    "SKU " + line.skuId() + " is not permitted to carry classification " + line.classification()
                            + " (BR-98)"));
        }

        // OD-C12: a PRIMARY line needs the authoritative Product Truth role; it is never derived from the anchor.
        boolean primary = line.classification() == Classification.PRIMARY;
        if (primary && line.productRole() == null && line.permittedClassifications().contains(Classification.PRIMARY)) {
            v.add(new Violation("PRODUCT_ROLE_REQUIRED", Level.LINE, null, ref, "SKU " + line.skuId()
                    + " has no Product Role; Admin must assign PANEL or SUPPORTING_PRODUCT before PRIMARY use"));
        }
        boolean supporting = primary && line.productRole() == ProductRole.SUPPORTING_PRODUCT;

        // BR-96 — PrimaryAnchorID. Every anchor targets a wall panel (Q-ROLE-1, owner 2026-12-28).
        String anchor = line.primaryAnchorRef();
        if (anchor != null) {
            Line owner = byRef.get(anchor);
            if (isPanel(line)) {
                v.add(new Violation("PANEL_ANCHORED", Level.LINE, null, ref,
                        "A wall panel is the owning Primary item and cannot carry a PrimaryAnchorID (G2-R7)"));
            } else if (owner == null) {
                v.add(new Violation("ANCHOR_UNKNOWN", Level.LINE, null, ref,
                        "PrimaryAnchorID " + anchor + " does not reference a line in this BOM"));
            } else if (!isPanel(owner)) {
                v.add(new Violation("ANCHOR_NOT_PRIMARY", Level.LINE, null, ref,
                        "PrimaryAnchorID must reference a PRIMARY line of a wall panel"));
            } else if (!Objects.equals(owner.layoutRef(), line.layoutRef())) {
                v.add(new Violation("ANCHOR_SCOPE", Level.LINE, null, ref,
                        "A line and its owning Primary must belong to the same Layout"));
            } else if (supporting && (line.zoneRef() == null || !line.zoneRef().equals(owner.zoneRef()))) {
                v.add(new Violation("ANCHOR_SCOPE", Level.LINE, null, ref,
                        "A supporting product must be in the same Zone as its wall panel (G2-R7)"));
            }
        } else if (line.classification() == Classification.OPTION) {
            v.add(new Violation("ANCHOR_REQUIRED", Level.LINE, null, ref,
                    "An OPTION line must carry the PrimaryAnchorID of its owning Primary item (BR-96a)"));
        } else if (supporting) {
            v.add(new Violation("ANCHOR_REQUIRED", Level.LINE, null, ref,
                    "A supporting product must carry the PrimaryAnchorID of its wall panel (BR-96a, G2-R7)"));
        }
    }

    private static boolean isPanel(Line line) {
        return line.classification() == Classification.PRIMARY && line.productRole() == ProductRole.PANEL;
    }

    private void checkCombination(List<Line> lines, Level level, Function<Line, String> scope, List<Violation> v) {
        Map<String, Set<Classification>> classes = new TreeMap<>();
        for (Line l : lines) {
            Set<Classification> set = classes.computeIfAbsent(scope.apply(l), k -> EnumSet.noneOf(Classification.class));
            if (l.classification() != null) {
                set.add(l.classification());
            }
        }
        classes.forEach((scopeRef, set) -> {
            boolean hasP = set.contains(Classification.PRIMARY);
            boolean hasO = set.contains(Classification.OPTION);
            boolean hasA = set.contains(Classification.ADD_ON);
            if (!hasP && (hasO || hasA)) {
                String combination = hasO && hasA ? "O + A without P" : hasO ? "O only" : "A only";
                v.add(new Violation("INVALID_COMBINATION", level, scopeRef, null,
                        "Invalid combination '" + combination + "' at " + level + " level " + scopeRef
                                + "; OPTION and ADD-ON both require a PRIMARY (BR-100)"));
            }
        });
    }

    private void checkPrimaryCounts(BomCalculationRequest request, List<Violation> v) {
        // OD-C12 decision 4: only PANEL-role lines count, by their Product Truth role and never by their anchor.
        List<Line> primaries = request.lines().stream()
                .filter(BomValidator::isPanel)
                .toList();
        // OD-Q33 (BOM extension): one Zone → one owning PRIMARY BOM line, counted by lines, not by skuId. The line
        // may carry any explicit quantity; several items of the same Primary SKU are one line with a larger quantity.
        Map<String, Integer> perZone = new TreeMap<>();
        Map<String, Set<String>> perLayoutDistinct = new TreeMap<>();
        for (Line l : primaries) {
            if (l.zoneRef() != null) {
                perZone.merge(l.layoutRef() + "/" + l.zoneRef(), 1, Integer::sum);
            }
            if (l.layoutRef() != null) {
                perLayoutDistinct.computeIfAbsent(l.layoutRef(), k -> new HashSet<>()).add(l.skuId());
            }
        }
        perZone.forEach((zone, count) -> {
            if (count > 1) {
                v.add(new Violation("ZONE_PRIMARY_LIMIT", Level.ZONE, zone, null,
                        "Zone " + zone + " has " + count + " PRIMARY BOM lines; a Zone allows exactly one PRIMARY line, "
                                + "even for the same skuId: record the quantity on one line (BR-90, OD-Q33)"));
            }
        });
        // BR-91 / OD-Q33: at most three distinct Primary skuIds per Layout; reuse across Zones is permitted.
        perLayoutDistinct.forEach((layout, skus) -> {
            if (skus.size() > MAX_PRIMARY_SKUS_PER_LAYOUT) {
                v.add(new Violation("LAYOUT_PRIMARY_LIMIT", Level.LAYOUT, layout, null,
                        "Layout " + layout + " has " + skus.size() + " distinct Primary SKUs; maximum is "
                                + MAX_PRIMARY_SKUS_PER_LAYOUT + " (BR-91, OD-Q33)"));
            }
        });
    }
}
