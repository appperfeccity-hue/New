package com.perfeccity.wallcraft.design.internal.publication;

import com.perfeccity.wallcraft.design.internal.layout.Layout;
import com.perfeccity.wallcraft.design.internal.zone.Zone;
import com.perfeccity.wallcraft.design.internal.zone.ZoneAssociation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Conditions a Design Template must meet before the Designer can publish it. Publication is Designer-controlled
 * and Save ≠ Publish (S1 §6). Validation level B (OD-Q33): geometry, topology, placement and Zone completeness
 * are re-checked by the publication command.
 */
public final class PublicationPolicy {

    private PublicationPolicy() {
    }

    public static List<String> structuralBlockers(List<Layout> layouts, Map<Long, List<Zone>> zonesByLayout,
                                                  int placementCount, int referenceBomLines) {
        List<String> blockers = new ArrayList<>();
        for (Layout layout : layouts) {
            if (!layout.geometryValidated()) {
                blockers.add("Layout " + layout.getLabel() + " has no validated geometry");
            } else if (zonesByLayout.getOrDefault(layout.getLayoutId(), List.of()).isEmpty()) {
                blockers.add("Layout " + layout.getLabel() + " has no Zones");
            } else if (zonesByLayout.get(layout.getLayoutId()).size() > ZoneAssociation.MAX_ZONES) {
                blockers.add("Layout " + layout.getLabel() + " has more than " + ZoneAssociation.MAX_ZONES
                        + " Zones (GR-08)");
            }
        }
        if (placementCount == 0) {
            blockers.add("The design has no Placements");
        }
        if (referenceBomLines == 0) {
            blockers.add("The Reference BOM is empty");
        }
        return blockers;
    }
}
