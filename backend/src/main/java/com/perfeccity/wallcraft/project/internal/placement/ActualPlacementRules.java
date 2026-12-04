package com.perfeccity.wallcraft.project.internal.placement;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** BR-90 / BR-91 applied to the actual placements of a project (OD-1.4; counting basis per Q-33). */
public final class ActualPlacementRules {

    public static final int MAX_PRIMARY_PER_LAYOUT = 3;

    private ActualPlacementRules() {
    }

    public record Fact(String layoutLabel, String zoneLabel, String skuId, String classification) {
    }

    public static List<String> check(List<Fact> facts, boolean distinctSkuBasis) {
        Map<String, Set<String>> perZone = new TreeMap<>();
        Map<String, Set<String>> perLayout = new TreeMap<>();
        Map<String, Integer> perLayoutLines = new TreeMap<>();
        for (Fact f : facts) {
            if ("PRIMARY".equals(f.classification())) {
                perZone.computeIfAbsent(f.layoutLabel() + "/" + f.zoneLabel(), k -> new HashSet<>()).add(f.skuId());
                perLayout.computeIfAbsent(f.layoutLabel(), k -> new HashSet<>()).add(f.skuId());
                perLayoutLines.merge(f.layoutLabel(), 1, Integer::sum);
            }
        }
        List<String> v = new ArrayList<>();
        perZone.forEach((z, s) -> {
            if (s.size() > 1) {
                v.add("Zone " + z + " would have " + s.size() + " Primary SKUs; only one is allowed (BR-90)");
            }
        });
        perLayout.forEach((l, s) -> {
            int count = distinctSkuBasis ? s.size() : perLayoutLines.get(l);
            if (count > MAX_PRIMARY_PER_LAYOUT) {
                v.add("Layout " + l + " would have " + count + " Primary SKUs; the maximum is 3 (BR-91)");
            }
        });
        return v;
    }
}
