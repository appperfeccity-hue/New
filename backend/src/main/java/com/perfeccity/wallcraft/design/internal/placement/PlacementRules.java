package com.perfeccity.wallcraft.design.internal.placement;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Primary SKU rules for Design placements. Owner decision OD-Q33 (2026-12-04, closes Q-33 and BR-92):
 * <ul>
 *   <li>Each Zone holds exactly one Primary SKU, identified by {@code skuId} (BR-90, OD-Q33).</li>
 *   <li>A Layout holds at most three distinct Primary {@code skuId}s (BR-91, OD-Q33).</li>
 *   <li>The same Primary {@code skuId} may be reused across Zones (BR-92, OD-Q33).</li>
 * </ul>
 * Validation level A (placement) uses {@link #check}; level B (publication) also uses {@link #completeness}.
 */
public final class PlacementRules {

    public static final int MAX_DISTINCT_PRIMARY_PER_LAYOUT = 3;

    private PlacementRules() {
    }

    public record PlacementFact(String layoutLabel, String zoneLabel, String skuId, String classification) {
    }

    public record ZoneKey(String layoutLabel, String zoneLabel) {
    }

    /** Level A: no Zone exceeds one Primary SKU and no Layout exceeds three distinct Primary SKU ids. */
    public static List<String> check(List<PlacementFact> placements) {
        Map<String, Set<String>> zonePrimaries = new TreeMap<>();
        Map<String, Set<String>> layoutDistinct = new TreeMap<>();
        for (PlacementFact p : placements) {
            if (!"PRIMARY".equals(p.classification())) {
                continue;
            }
            zonePrimaries.computeIfAbsent(p.layoutLabel() + "/" + p.zoneLabel(), k -> new HashSet<>()).add(p.skuId());
            layoutDistinct.computeIfAbsent(p.layoutLabel(), k -> new HashSet<>()).add(p.skuId());
        }
        List<String> v = new ArrayList<>();
        zonePrimaries.forEach((zone, skus) -> {
            if (skus.size() > 1) {
                v.add("Zone " + zone + " has " + skus.size() + " Primary SKUs; a Zone allows exactly one (BR-90, OD-Q33)");
            }
        });
        layoutDistinct.forEach((layout, skus) -> {
            if (skus.size() > MAX_DISTINCT_PRIMARY_PER_LAYOUT) {
                v.add("Layout " + layout + " has " + skus.size() + " distinct Primary SKUs; the maximum is "
                        + MAX_DISTINCT_PRIMARY_PER_LAYOUT + " (BR-91, OD-Q33)");
            }
        });
        return v;
    }

    /** Level B: every Zone of the design holds a Primary SKU; an empty Zone cannot be published (OD-Q33). */
    public static List<String> completeness(List<ZoneKey> zones, List<PlacementFact> placements) {
        Set<String> withPrimary = new HashSet<>();
        for (PlacementFact p : placements) {
            if ("PRIMARY".equals(p.classification())) {
                withPrimary.add(p.layoutLabel() + "/" + p.zoneLabel());
            }
        }
        List<String> v = new ArrayList<>();
        for (ZoneKey z : zones) {
            String key = z.layoutLabel() + "/" + z.zoneLabel();
            if (!withPrimary.contains(key)) {
                v.add("Zone " + key + " has no Primary SKU; every Zone must hold exactly one before publication (OD-Q33)");
            }
        }
        return v;
    }
}
