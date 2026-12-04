package com.perfeccity.wallcraft.design.internal.placement;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Primary SKU count rules for placements (approved, OD-1.4): at most one Primary SKU per Zone (BR-90) and at most
 * three Primary SKUs per wall Layout (BR-91). Whether a Zone may have zero Primary SKUs is open (Q-33a) and is not
 * enforced; the layout counting basis is configurable (Q-33b).
 */
public final class PlacementRules {

    public static final int MAX_PRIMARY_PER_LAYOUT = 3;

    private PlacementRules() {
    }

    public record PlacementFact(String layoutLabel, String zoneLabel, String skuId, String classification) {
    }

    public static List<String> check(List<PlacementFact> placements, boolean distinctSkuBasis) {
        Map<String, Set<String>> zonePrimaries = new TreeMap<>();
        Map<String, Set<String>> layoutDistinct = new TreeMap<>();
        Map<String, Integer> layoutLines = new TreeMap<>();
        for (PlacementFact p : placements) {
            if (!"PRIMARY".equals(p.classification())) {
                continue;
            }
            zonePrimaries.computeIfAbsent(p.layoutLabel() + "/" + p.zoneLabel(), k -> new HashSet<>()).add(p.skuId());
            layoutDistinct.computeIfAbsent(p.layoutLabel(), k -> new HashSet<>()).add(p.skuId());
            layoutLines.merge(p.layoutLabel(), 1, Integer::sum);
        }
        List<String> v = new ArrayList<>();
        zonePrimaries.forEach((zone, skus) -> {
            if (skus.size() > 1) {
                v.add("Zone " + zone + " has " + skus.size() + " Primary SKUs; a single Zone allows only one (BR-90)");
            }
        });
        Map<String, Integer> counts = new TreeMap<>();
        if (distinctSkuBasis) {
            layoutDistinct.forEach((k, s) -> counts.put(k, s.size()));
        } else {
            counts.putAll(layoutLines);
        }
        counts.forEach((layout, count) -> {
            if (count > MAX_PRIMARY_PER_LAYOUT) {
                v.add("Layout " + layout + " has " + count + " Primary SKUs; the maximum is " + MAX_PRIMARY_PER_LAYOUT + " (BR-91)");
            }
        });
        return v;
    }
}
