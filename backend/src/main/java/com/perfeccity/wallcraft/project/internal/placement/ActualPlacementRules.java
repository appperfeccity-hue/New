package com.perfeccity.wallcraft.project.internal.placement;

import com.perfeccity.wallcraft.product.api.ProductRole;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Validation level C (OD-Q33): Consultant configuration preserves the published design's structural rules.
 * <ul>
 *   <li>Each Zone keeps exactly one Primary <em>placement</em>, whatever its {@code skuId} (BR-90, OD-Q33).</li>
 *   <li>A Layout keeps at most three distinct Primary {@code skuId}s; reuse is permitted (BR-91, BR-92, OD-Q33).</li>
 *   <li>A placement stays inside its source Zone; Zone and Layout topology are never changed (BR-30, BR-52).</li>
 * </ul>
 */
public final class ActualPlacementRules {

    public static final int MAX_DISTINCT_PRIMARY_PER_LAYOUT = 3;

    private ActualPlacementRules() {
    }

    public record Fact(String layoutLabel, String zoneLabel, String skuId, String classification, ProductRole role) {

        /** Only PANEL-role SKUs are geometric Primary placements (OD-C12 decision 5, G2-R6). */
        boolean panel() {
            return "PRIMARY".equals(classification) && role == ProductRole.PANEL;
        }
    }

    public static List<String> check(List<Fact> facts, Set<String> zoneKeys) {
        Map<String, Integer> perZone = new TreeMap<>();
        Map<String, Set<String>> perLayout = new TreeMap<>();
        for (Fact f : facts) {
            if (f.panel()) {
                perZone.merge(f.layoutLabel() + "/" + f.zoneLabel(), 1, Integer::sum);
                perLayout.computeIfAbsent(f.layoutLabel(), k -> new HashSet<>()).add(f.skuId());
            }
        }
        List<String> v = new ArrayList<>();
        for (String zone : new java.util.TreeSet<>(zoneKeys)) {
            if (!perZone.containsKey(zone)) {
                v.add("Zone " + zone + " would have no Primary placement; exactly one is required (OD-Q33)");
            }
        }
        perZone.forEach((z, count) -> {
            if (count > 1) {
                v.add("Zone " + z + " would have " + count + " Primary placements; exactly one is allowed (BR-90, OD-Q33)");
            }
        });
        perLayout.forEach((l, s) -> {
            if (s.size() > MAX_DISTINCT_PRIMARY_PER_LAYOUT) {
                v.add("Layout " + l + " would have " + s.size() + " distinct Primary SKUs; the maximum is "
                        + MAX_DISTINCT_PRIMARY_PER_LAYOUT + " (BR-91, OD-Q33)");
            }
        });
        return v;
    }

    /**
     * BR-30 / BR-52: an actual placement position must lie inside the polygon of its source Zone (boundary
     * inclusive), the same containment the design module applies. Null coordinates mean "not positioned".
     */
    public static boolean insideZone(List<List<Double>> polygon, BigDecimal xMm, BigDecimal yMm) {
        if (xMm == null || yMm == null) {
            return true;
        }
        if (polygon == null || polygon.size() < 3) {
            return false;
        }
        double x = xMm.doubleValue();
        double y = yMm.doubleValue();
        boolean inside = false;
        for (int i = 0, j = polygon.size() - 1; i < polygon.size(); j = i++) {
            double xi = polygon.get(i).get(0), yi = polygon.get(i).get(1);
            double xj = polygon.get(j).get(0), yj = polygon.get(j).get(1);
            double cross = (xj - xi) * (y - yi) - (yj - yi) * (x - xi);
            if (Math.abs(cross) < 1e-6 && Math.min(xi, xj) - 1e-6 <= x && x <= Math.max(xi, xj) + 1e-6
                    && Math.min(yi, yj) - 1e-6 <= y && y <= Math.max(yi, yj) + 1e-6) {
                return true;
            }
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) {
                inside = !inside;
            }
        }
        return inside;
    }
}
