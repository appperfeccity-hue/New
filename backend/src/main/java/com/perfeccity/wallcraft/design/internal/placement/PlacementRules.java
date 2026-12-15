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
 *   <li>Each Zone holds exactly one Primary <em>placement</em> (BR-90, OD-Q33 clarification 2026-12-04). Two Primary
 *       placements in one Zone are rejected even when they reference the same {@code skuId}.</li>
 *   <li>A Layout holds at most three distinct Primary {@code skuId}s (BR-91, OD-Q33).</li>
 *   <li>The same Primary {@code skuId} may be reused across Zones (BR-92, OD-Q33).</li>
 * </ul>
 * The one-placement-per-Zone limit and the three-distinct-{@code skuId} limit are separate validations.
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

    /** Level A: no Zone exceeds one Primary placement and no Layout exceeds three distinct Primary SKU ids. */
    public static List<String> check(List<PlacementFact> placements) {
        Map<String, Integer> zonePrimaries = new TreeMap<>();
        Map<String, Set<String>> layoutDistinct = new TreeMap<>();
        for (PlacementFact p : placements) {
            if (!"PRIMARY".equals(p.classification())) {
                continue;
            }
            zonePrimaries.merge(p.layoutLabel() + "/" + p.zoneLabel(), 1, Integer::sum);
            layoutDistinct.computeIfAbsent(p.layoutLabel(), k -> new HashSet<>()).add(p.skuId());
        }
        List<String> v = new ArrayList<>();
        zonePrimaries.forEach((zone, count) -> {
            if (count > 1) {
                v.add("Zone " + zone + " has " + count + " Primary placements; a Zone allows exactly one Primary "
                        + "placement, even for the same skuId (BR-90, OD-Q33)");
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
                v.add("Zone " + key + " has no Primary placement; every Zone must hold exactly one before publication (OD-Q33)");
            }
        }
        return v;
    }
}
