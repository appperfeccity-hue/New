package com.perfeccity.wallcraft.bomcalculation.internal.validation;

import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest.Classification;
import com.perfeccity.wallcraft.bomcalculation.api.BomCalculationRequest.Line;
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
 *   <li>BR-90: at most one Primary SKU per Zone. BR-91: at most 3 Primary SKUs per wall Layout.</li>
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

        // BR-96 — PrimaryAnchorID.
        String anchor = line.primaryAnchorRef();
        if (anchor != null) {
            Line owner = byRef.get(anchor);
            if (owner == null) {
                v.add(new Violation("ANCHOR_UNKNOWN", Level.LINE, null, ref,
                        "PrimaryAnchorID " + anchor + " does not reference a line in this BOM"));
            } else if (owner.classification() != Classification.PRIMARY || owner.primaryAnchorRef() != null) {
                v.add(new Violation("ANCHOR_NOT_PRIMARY", Level.LINE, null, ref,
                        "PrimaryAnchorID must reference an owning PRIMARY item"));
            } else if (anchor.equals(ref)) {
                v.add(new Violation("ANCHOR_SELF", Level.LINE, null, ref, "A line cannot anchor to itself"));
            } else if (!Objects.equals(owner.layoutRef(), line.layoutRef())) {
                v.add(new Violation("ANCHOR_SCOPE", Level.LINE, null, ref,
                        "A line and its owning Primary must belong to the same Layout"));
            }
        } else if (line.classification() == Classification.OPTION) {
            v.add(new Violation("ANCHOR_REQUIRED", Level.LINE, null, ref,
                    "An OPTION line must carry the PrimaryAnchorID of its owning Primary item (BR-96a)"));
        }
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
        // Owning Primary items are PRIMARY lines without an anchor; anchored PRIMARY lines are child items.
        List<Line> primaries = request.lines().stream()
                .filter(l -> l.classification() == Classification.PRIMARY && l.primaryAnchorRef() == null)
                .toList();
        Map<String, Set<String>> perZone = new TreeMap<>();
        Map<String, Set<String>> perLayoutDistinct = new TreeMap<>();
        Map<String, Integer> perLayoutLines = new TreeMap<>();
        for (Line l : primaries) {
            if (l.zoneRef() != null) {
                perZone.computeIfAbsent(l.layoutRef() + "/" + l.zoneRef(), k -> new HashSet<>()).add(l.skuId());
            }
            if (l.layoutRef() != null) {
                perLayoutDistinct.computeIfAbsent(l.layoutRef(), k -> new HashSet<>()).add(l.skuId());
                perLayoutLines.merge(l.layoutRef(), 1, Integer::sum);
            }
        }
        perZone.forEach((zone, skus) -> {
            if (skus.size() > 1) {
                v.add(new Violation("ZONE_PRIMARY_LIMIT", Level.ZONE, zone, null,
                        "Zone " + zone + " has " + skus.size() + " Primary SKUs; only one is allowed (BR-90)"));
            }
        });
        boolean distinct = request.primaryCountBasis() == BomCalculationRequest.PrimaryCountBasis.DISTINCT_SKU;
        Map<String, Integer> counts = new TreeMap<>();
        if (distinct) {
            perLayoutDistinct.forEach((k, s) -> counts.put(k, s.size()));
        } else {
            counts.putAll(perLayoutLines);
        }
        counts.forEach((layout, count) -> {
            if (count > MAX_PRIMARY_SKUS_PER_LAYOUT) {
                v.add(new Violation("LAYOUT_PRIMARY_LIMIT", Level.LAYOUT, layout, null,
                        "Layout " + layout + " has " + count + (distinct ? " distinct Primary SKUs" : " Primary lines")
                                + "; maximum is " + MAX_PRIMARY_SKUS_PER_LAYOUT + " (BR-91)"));
            }
        });
    }
}
